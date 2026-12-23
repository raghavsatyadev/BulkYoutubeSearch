package io.github.raghavsatyadev.support.core

import android.app.Application
import android.widget.Toast
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.util.DebugLogger
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import io.github.raghavsatyadev.appkit.diagnostics.AndroidDiagnosticsPlatform
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsConfig
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.settings.AgentSettingsDrop
import io.github.raghavsatyadev.support.AppLog
import io.github.raghavsatyadev.support.BuildConfig
import io.github.raghavsatyadev.support.R
import io.github.raghavsatyadev.support.database.RoomDBUtil
import io.github.raghavsatyadev.support.extensions.AppExtensions.kotlinFileName
import io.github.raghavsatyadev.support.extensions.GoogleExtensions.checkPlayServiceAvailability
import io.github.raghavsatyadev.support.networking.KtorUtil
import io.github.raghavsatyadev.support.networking.imageHttpClient
import io.github.raghavsatyadev.support.preferences.SettingsTransfer
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job

class CoreApp : Application(), CoroutineScope {

  private lateinit var job: Job

  private val handler = CoroutineExceptionHandler { _, exception ->
    AppLog.loge(false, kotlinFileName, "handler", exception, Exception())
  }

  override val coroutineContext: CoroutineContext
    get() {
      var context = Dispatchers.Main + job
      if (!BuildConfig.DEBUG) context += handler
      return context
    }

  companion object {
    @Volatile
    lateinit var instance: CoreApp
      private set
  }

  override fun onCreate() {
    super.onCreate()
    instance = this
    setupDiagnostics()
    job = Job()
    val settings = SettingsTransfer(this)
    AgentSettingsDrop(this, this, settings::exportJson, settings::importJson).register(this)

    setupGoogleServices()
    RoomDBUtil.getDatabase()
    KtorUtil.httpClient
    setupCoil()
  }

  private fun setupDiagnostics() {
    // Opt-in only: nothing is written until the user agrees.
    DiagnosticsManager.initialize(
      DiagnosticsConfig(
        appName = "Bulk YouTube Search",
        appVersion = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty(),
        githubRepo = "raghavsatyadev/BulkYoutubeSearch",
      ),
      AndroidDiagnosticsPlatform(this),
    )
  }

  private fun setupCoil() {
    SingletonImageLoader.setSafe {
      ImageLoader.Builder(instance)
        .components { add(KtorNetworkFetcherFactory(httpClient = ::imageHttpClient)) }
        .memoryCache { MemoryCache.Builder().maxSizePercent(instance, 0.25).build() }
        .diskCache {
          DiskCache.Builder()
            .directory(cacheDir.resolve("image_cache"))
            .maxSizeBytes(5 * 1024 * 1024)
            .build()
        }
        .apply { if (BuildConfig.DEBUG) logger(DebugLogger()) }
        .build()
    }
  }

  private fun setupGoogleServices() {
    if (checkPlayServiceAvailability()) {
      // Mobile Ads starts later, once UMP consent allows ad requests (see AdConsent).
      if (!BuildConfig.DEBUG) {
        FirebaseApp.initializeApp(this)
        Firebase.appCheck.installAppCheckProviderFactory(
          PlayIntegrityAppCheckProviderFactory.getInstance()
        )
      }
    } else {
      Toast.makeText(this, R.string.warning_update_play_service, Toast.LENGTH_SHORT).show()
    }
  }

  override fun onTerminate() {
    job.cancel()
    super.onTerminate()
  }
}
