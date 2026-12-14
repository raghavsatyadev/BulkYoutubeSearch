package io.github.raghavsatyadev.bys.update

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import io.github.raghavsatyadev.support.extensions.FileExtensions.getUriForFile
import io.github.raghavsatyadev.support.networking.KtorUtil
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** A GitHub release newer than the installed app, with its APK asset. */
data class AppUpdate(val version: String, val notes: String, val url: String, val size: Long)

/** Finds, downloads and installs the APK of the latest GitHub release. */
object GitHubUpdater {
  private const val LATEST_RELEASE_URL =
    "https://api.github.com/repos/raghavsatyadev/BulkYoutubeSearch/releases/latest"
  private const val APK_MIME = "application/vnd.android.package-archive"
  private const val TIMEOUT_MILLIS = 30_000
  private const val BUFFER_BYTES = 64 * 1024

  /**
   * The latest release if it is newer than [installedVersion] and has an APK, else null. Throws
   * when GitHub cannot be reached.
   */
  suspend fun findUpdate(installedVersion: String): AppUpdate? {
    val body =
      try {
        KtorUtil.httpClient
          .get(LATEST_RELEASE_URL) { header("Accept", "application/vnd.github+json") }
          .bodyAsText()
      } catch (e: ClientRequestException) {
        // No published release yet.
        if (e.response.status == HttpStatusCode.NotFound) return null
        throw e
      }
    val release = JSONObject(body)
    val version = release.getString("tag_name").removePrefix("v")
    if (!isNewer(version, installedVersion)) return null
    val assets = release.getJSONArray("assets")
    val apk =
      (0 until assets.length())
        .map { assets.getJSONObject(it) }
        .firstOrNull { it.getString("name").endsWith(".apk") } ?: return null
    return AppUpdate(
      version = version,
      notes = if (release.isNull("body")) "" else release.getString("body").trim(),
      url = apk.getString("browser_download_url"),
      size = apk.getLong("size"),
    )
  }

  /** Compares dotted version numbers part by part; suffixes such as `-beta` are ignored. */
  private fun isNewer(candidate: String, installed: String): Boolean {
    fun parts(version: String) =
      version.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
    val new = parts(candidate)
    val old = parts(installed)
    for (i in 0 until maxOf(new.size, old.size)) {
      val difference = new.getOrElse(i) { 0 }.compareTo(old.getOrElse(i) { 0 })
      if (difference != 0) return difference > 0
    }
    return false
  }

  /**
   * Downloads the APK into the cache and returns it. Uses a plain connection: the shared Ktor
   * client logs and caches whole bodies and gives up after ten seconds.
   */
  suspend fun download(context: Context, update: AppUpdate, onProgress: (Float) -> Unit): File =
    withContext(Dispatchers.IO) {
      val folder = File(context.cacheDir, "updates").apply { mkdirs() }
      val apk = File(folder, "BYS-${update.version.replace(Regex("[^0-9A-Za-z._-]"), "_")}.apk")
      if (apk.length() == update.size) return@withContext apk
      // Older downloads and unfinished parts are of no further use.
      folder.listFiles()?.forEach { it.delete() }
      if (!update.url.startsWith("https://")) throw IOException("Not an HTTPS download")

      val part = File(folder, "${apk.name}.part")
      val connection = URL(update.url).openConnection() as HttpURLConnection
      try {
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
          throw IOException("HTTP ${connection.responseCode}")
        }
        connection.inputStream.use { input ->
          part.outputStream().use { output ->
            val buffer = ByteArray(BUFFER_BYTES)
            var total = 0L
            var percent = 0
            while (true) {
              ensureActive()
              val read = input.read(buffer)
              if (read < 0) break
              output.write(buffer, 0, read)
              total += read
              val now = (total * 100 / update.size.coerceAtLeast(1)).toInt()
              if (now != percent) {
                percent = now
                onProgress(now.coerceAtMost(100) / 100f)
              }
            }
          }
        }
      } finally {
        connection.disconnect()
      }
      if (part.length() != update.size || !part.renameTo(apk)) {
        throw IOException("Incomplete download")
      }
      apk
    }

  fun canInstall(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
      context.packageManager.canRequestPackageInstalls()

  /** The system screen where the user lets this app install APKs. */
  @RequiresApi(Build.VERSION_CODES.O)
  fun installSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())

  fun installIntent(context: Context, apk: File): Intent =
    Intent(Intent.ACTION_VIEW)
      .setDataAndType(apk.getUriForFile(context), APK_MIME)
      .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}
