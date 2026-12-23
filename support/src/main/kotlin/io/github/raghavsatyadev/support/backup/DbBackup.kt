package io.github.raghavsatyadev.support.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.annotation.Keep
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toJsonString
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toKotlinObject
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetail
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetailDataUtil
import io.github.raghavsatyadev.support.models.db.song_detail.SongRetrievalMode
import io.github.raghavsatyadev.support.models.db.song_review.SongReview
import io.github.raghavsatyadev.support.models.db.song_review.SongReviewDataUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException

/** Everything the app cannot get back on its own: the found songs and their reviews. */
@Keep
@Serializable
data class DbBackupFile(
  val savedAt: Long,
  val songs: List<SongDetail>,
  val reviews: List<SongReview>,
)

/**
 * Keeps a copy of the database in the picked videos folder. That folder is shared storage, so the
 * copy survives an uninstall; picking the folder again after a reinstall brings the data back.
 */
object DbBackup {
  const val FILE_NAME = "bys_backup.json"
  const val TEMP_FILE_NAME = "bys_backup.tmp.json"
  private const val MIME = "application/json"
  private val ioMutex = Mutex()

  /**
   * Writes the backup into [treeUri] safely so the folder always retains a readable copy. Returns
   * false when there are no reviews yet, so an empty database never replaces a good backup. Throws
   * [SecurityException] without write access.
   */
  suspend fun write(context: Context, treeUri: Uri): Boolean =
    withContext(Dispatchers.IO) {
      ioMutex.withLock {
        val reviews = SongReviewDataUtil.dao.getAll()
        if (reviews.isEmpty()) return@withLock false
        val songs = SongDetailDataUtil.getInstance().getAllSorted(SongRetrievalMode.ALL)
        val json = DbBackupFile(System.currentTimeMillis(), songs, reviews).toJsonString()
        val bytes = json.toByteArray()
        val resolver = context.contentResolver
        var existingMain = find(resolver, treeUri, FILE_NAME)
        val existingTemp = find(resolver, treeUri, TEMP_FILE_NAME)

        // A damaged main next to a good temp: drop the main, so the temp stays until a new main is
        // written and verified.
        if (
          existingMain != null &&
            existingTemp != null &&
            !isReadable(resolver, existingMain) &&
            isReadable(resolver, existingTemp)
        ) {
          val damaged = existingMain
          val deleted = runCatching {
            DocumentsContract.deleteDocument(resolver, damaged)
          }
            .getOrDefault(false)
          if (!deleted) error("Could not replace damaged $FILE_NAME")
          existingMain = null
        }

        if (existingMain == null && existingTemp != null) {
          // Only the temp copy exists; write and verify the main file before touching temp.
          val newMain = createAndVerify(resolver, treeUri, FILE_NAME, bytes)
          if (newMain != existingTemp) {
            runCatching { DocumentsContract.deleteDocument(resolver, existingTemp) }
          }
          return@withLock true
        }

        // Safe to remove a leftover temp file: main is readable, or neither file is.
        if (existingTemp != null) {
          runCatching { DocumentsContract.deleteDocument(resolver, existingTemp) }
        }

        val tempUri = createAndVerify(resolver, treeUri, TEMP_FILE_NAME, bytes)

        val oldMain = existingMain
        if (oldMain != null) {
          val deleted = runCatching {
            DocumentsContract.deleteDocument(resolver, oldMain)
          }
            .getOrDefault(false)
          if (!deleted) {
            error("Could not replace existing $FILE_NAME")
          }
        }

        val renamed = runCatching {
          DocumentsContract.renameDocument(resolver, tempUri, FILE_NAME)
        }
          .getOrNull()
        val mainAfterRename = if (renamed != null) find(resolver, treeUri, FILE_NAME) else null
        if (mainAfterRename == null) {
          // Provider refused rename or changed the name; fall back to creating main while temp
          // stays intact.
          val fallbackTarget = if (renamed != null) renamed else tempUri
          createAndVerify(resolver, treeUri, FILE_NAME, bytes)
          runCatching { DocumentsContract.deleteDocument(resolver, fallbackTarget) }
        }
        true
      }
    }

  /**
   * Merges the backup in [treeUri] into the database: only songs missing locally or without a link,
   * and reviews only where the backup's is newer. Uses the newest readable file of main and temp:
   * temp is the newer one when a write was cut off. Returns how many reviews it brought back.
   */
  suspend fun restore(context: Context, treeUri: Uri): Int =
    withContext(Dispatchers.IO) {
      ioMutex.withLock {
        val resolver = context.contentResolver
        val mainFile = find(resolver, treeUri, FILE_NAME)
        val tempFile = find(resolver, treeUri, TEMP_FILE_NAME)
        if (mainFile == null && tempFile == null) return@withLock 0

        val backup = readPreferredBackup(resolver, mainFile, tempFile)
        val songUtil = SongDetailDataUtil.getInstance()
        val existingSongs = songUtil.getAllSorted(SongRetrievalMode.ALL).associateBy { it.oldTitle }
        val songsToRestore =
          backup.songs.filter { song ->
            val local = existingSongs[song.oldTitle]
            local == null || local.link.isEmpty()
          }
        if (songsToRestore.isNotEmpty()) {
          songUtil.upsert(ArrayList(songsToRestore))
        }
        val dao = SongReviewDataUtil.dao
        val existing = dao.getAll().associateBy { it.oldTitle }
        val newer =
          backup.reviews.filter { it.reviewedAt > (existing[it.oldTitle]?.reviewedAt ?: -1) }
        newer.forEach { dao.upsert(it) }
        newer.size
      }
    }

  /**
   * Renames damaged backup file(s) in [treeUri] to `bys_backup.damaged-<time>.json` so the original
   * bytes are preserved before writing a new backup. Returns true if no unreadable backup file
   * remains at the active names.
   */
  suspend fun quarantineDamaged(context: Context, treeUri: Uri): Boolean =
    withContext(Dispatchers.IO) {
      ioMutex.withLock {
        val resolver = context.contentResolver
        val stamp = System.currentTimeMillis()
        var ok = true
        find(resolver, treeUri, FILE_NAME)?.let { main ->
          val renamed = runCatching {
            DocumentsContract.renameDocument(resolver, main, "bys_backup.damaged-$stamp.json")
          }
            .getOrNull()
          if (renamed == null || find(resolver, treeUri, FILE_NAME) != null) ok = false
        }
        find(resolver, treeUri, TEMP_FILE_NAME)?.let { temp ->
          val renamed = runCatching {
            DocumentsContract.renameDocument(
              resolver,
              temp,
              "bys_backup.damaged-$stamp.tmp.json",
            )
          }
            .getOrNull()
          if (renamed == null || find(resolver, treeUri, TEMP_FILE_NAME) != null) ok = false
        }
        ok
      }
    }

  private fun readPreferredBackup(
    resolver: ContentResolver,
    mainFile: Uri?,
    tempFile: Uri?,
  ): DbBackupFile {
    val results =
      listOfNotNull(mainFile, tempFile).map { uri ->
        runCatching { readAndDecode(resolver, uri) }
          .onFailure { if (it is CancellationException) throw it }
      }
    results
      .mapNotNull { it.getOrNull() }
      .maxByOrNull { it.savedAt }
      ?.let {
        return it
      }
    val errors = results.mapNotNull { it.exceptionOrNull() }
    // Report damage only when every file is damaged: a file that merely could not be read now may
    // still be good, and the caller moves damaged files aside.
    throw errors.firstOrNull { it !is SerializationException } ?: errors.first()
  }

  private fun isReadable(resolver: ContentResolver, uri: Uri): Boolean =
    try {
      readAndDecode(resolver, uri)
      true
    } catch (_: SerializationException) {
      false
    }

  private fun createAndVerify(
    resolver: ContentResolver,
    treeUri: Uri,
    displayName: String,
    bytes: ByteArray,
  ): Uri {
    val uri =
      DocumentsContract.createDocument(resolver, root(treeUri), MIME, displayName)
        ?: error("Could not create $displayName")
    try {
      // "wt" truncates; plain "w" can leave old bytes after a shorter file.
      requireNotNull(resolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
      readAndDecode(resolver, uri)
      return uri
    } catch (e: Throwable) {
      runCatching { DocumentsContract.deleteDocument(resolver, uri) }
      throw e
    }
  }

  private fun readAndDecode(resolver: ContentResolver, uri: Uri): DbBackupFile =
    requireNotNull(resolver.openInputStream(uri))
      .use { it.readBytes().decodeToString() }
      .toKotlinObject<DbBackupFile>()

  private fun root(treeUri: Uri): Uri =
    DocumentsContract.buildDocumentUriUsingTree(
      treeUri,
      DocumentsContract.getTreeDocumentId(treeUri),
    )

  private fun find(resolver: ContentResolver, treeUri: Uri, fileName: String): Uri? {
    val children =
      DocumentsContract.buildChildDocumentsUriUsingTree(
        treeUri,
        DocumentsContract.getTreeDocumentId(treeUri),
      )
    val projection = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME)
    resolver.query(children, projection, null, null, null)?.use { cursor ->
      while (cursor.moveToNext()) {
        if (cursor.getString(1) == fileName) {
          return DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(0))
        }
      }
    }
    return null
  }

  /** True when the app may write into [treeUri]; folders picked before backups were read-only. */
  fun canWrite(context: Context, treeUri: Uri): Boolean =
    context.contentResolver.persistedUriPermissions.any {
      it.uri == treeUri && it.isWritePermission
    }
}
