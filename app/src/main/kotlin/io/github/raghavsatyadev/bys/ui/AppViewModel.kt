package io.github.raghavsatyadev.bys.ui

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.support.StorageUtils
import io.github.raghavsatyadev.support.core.CoreApp
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toJsonString
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toKotlinObject
import io.github.raghavsatyadev.support.getFileNameFromUri
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetail
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetailDataUtil
import io.github.raghavsatyadev.support.models.db.song_detail.SongRetrievalMode
import io.github.raghavsatyadev.support.models.general.APIKeyDetail
import io.github.raghavsatyadev.support.networking.APIs
import io.github.raghavsatyadev.support.networking.YoutubeApiErrorKind
import io.github.raghavsatyadev.support.networking.YoutubeApiException
import io.github.raghavsatyadev.support.preferences.AppPrefsUtil
import io.github.raghavsatyadev.support.work_manager.SearchStopReason
import io.github.raghavsatyadev.support.work_manager.YoutubeSearchUtil
import io.github.raghavsatyadev.support.work_manager.YoutubeSearchWorker
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** One state holder for the app: the screens are small and share the same data. */
class AppViewModel(private val savedStateHandle: SavedStateHandle = SavedStateHandle()) :
  ViewModel() {
  private val songs = SongDetailDataUtil.getInstance()

  private fun <T> kotlinx.coroutines.flow.Flow<T>.state(initial: T): StateFlow<T> =
    stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initial)

  /** Found songs, sorted by title; null until the first read arrives. */
  val foundSongs: StateFlow<List<SongDetail>?> = songs.getAllSortedLive().state(null)
  val foundCount: StateFlow<Long> = songs.getCountLive(SongRetrievalMode.FOUND).state(0L)
  val remainingCount: StateFlow<Long> = songs.getCountLive(SongRetrievalMode.NOT_FOUND).state(0L)
  val stoppedCount: StateFlow<Long> = songs.getCountLive(SongRetrievalMode.STOPPED).state(0L)
  val keys: StateFlow<List<APIKeyDetail>?> = AppPrefsUtil.getKeyDetails().state(null)
  val oneTimeRunning: StateFlow<Boolean> = YoutubeSearchWorker.oneTimeRunning().state(false)
  val oneTimeWaitingForNetwork: StateFlow<Boolean> =
    YoutubeSearchWorker.oneTimeWaitingForNetwork().state(false)
  val searchStopReason: StateFlow<SearchStopReason?> =
    YoutubeSearchWorker.lastStopReason().state(null)
  val periodicRunning: StateFlow<Boolean> = YoutubeSearchWorker.periodicRunning().state(false)

  private val _selectedFile = MutableStateFlow(savedStateHandle.get<String>(KEY_SELECTED_FILE))
  /** The name of the picked list of video names, once it was read. */
  val selectedFile: StateFlow<String?> = _selectedFile.asStateFlow()

  private val _bulkQueries =
    MutableStateFlow<List<String>>(
      savedStateHandle.get<ArrayList<String>>(KEY_BULK_QUERIES).orEmpty()
    )
  val bulkQueries: StateFlow<List<String>> = _bulkQueries.asStateFlow()

  var bulkDraft by mutableStateOf(savedStateHandle.get<String>(KEY_BULK_DRAFT).orEmpty())
    private set

  // Secrets stay in memory only (never in SavedStateHandle / disk).
  var pendingApiKey by mutableStateOf("")
    private set

  private val _deletingApiKey = MutableStateFlow<APIKeyDetail?>(null)
  val deletingApiKey: StateFlow<APIKeyDetail?> = _deletingApiKey.asStateFlow()

  private val _savingApiKey = MutableStateFlow(false)
  val savingApiKey: StateFlow<Boolean> = _savingApiKey.asStateFlow()

  private val _apiKeyError = MutableStateFlow<String?>(null)
  val apiKeyError: StateFlow<String?> = _apiKeyError.asStateFlow()

  fun updatePendingApiKey(value: String) {
    pendingApiKey = value
    if (_apiKeyError.value != null) _apiKeyError.value = null
  }

  fun clearApiKeyError() {
    _apiKeyError.value = null
  }

  fun setDeletingApiKey(detail: APIKeyDetail?) {
    _deletingApiKey.value = detail
  }

  fun updateBulkQueries(queries: List<String>) {
    _bulkQueries.value = queries
    savedStateHandle[KEY_BULK_QUERIES] = capForSavedState(queries)
  }

  /** Appends committed queries against the latest list so rapid events cannot drop earlier ones. */
  fun addBulkQueries(queries: List<String>) {
    if (queries.isEmpty()) return
    updateBulkQueries((_bulkQueries.value + queries).distinct())
  }

  fun updateBulkDraft(draft: String) {
    bulkDraft = draft
    savedStateHandle[KEY_BULK_DRAFT] = draft.take(MAX_SAVED_DRAFT_CHARS)
  }

  fun absorbInitialBulkQueries(initial: List<String>) = addBulkQueries(initial)

  fun setupData() {
    viewModelScope.launch(Dispatchers.IO) {
      YoutubeSearchUtil.seedBuiltInKeys()
      YoutubeSearchUtil.setupData()
    }
  }

  @Volatile private var releaseDatesDone = false
  @Volatile private var releaseDatesInFlight = false

  /** Fetches missing release dates until one pass succeeds; retries after offline failures. */
  fun backfillReleaseDates() {
    if (releaseDatesDone || releaseDatesInFlight) return
    releaseDatesInFlight = true
    viewModelScope.launch(Dispatchers.IO) {
      try {
        val succeeded = runCatching {
          YoutubeSearchUtil.backfillReleaseDates()
        }
          .onFailure { if (it is CancellationException) throw it }
          .getOrDefault(false)
        if (succeeded) releaseDatesDone = true
      } finally {
        releaseDatesInFlight = false
      }
    }
  }

  fun searchVideos() {
    viewModelScope.launch(Dispatchers.IO) { YoutubeSearchWorker.startWorker() }
  }

  /** Resets consecutive empty-search counts for stopped songs and starts a search. */
  fun retryStoppedSongs() {
    viewModelScope.launch(Dispatchers.IO) {
      songs.resetStoppedEmptySearchCounts()
      YoutubeSearchWorker.startWorker()
    }
  }

  /** Saves pasted or typed bulk queries as the active list and kicks off YouTube search. */
  fun queueBulkQueries(queries: List<String>) {
    val cleaned = queries.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (cleaned.isEmpty()) return
    viewModelScope.launch(Dispatchers.IO) {
      val saved = runCatching {
        YoutubeSearchUtil.importVideoNames(ArrayList(cleaned).toJsonString())
        songs.resetEmptySearchCounts(cleaned)
      }
        .onFailure { if (it is CancellationException) throw it }
        .isSuccess
      if (!saved) {
        withContext(Dispatchers.Main) {
          // The canvas cleared its chips on submit; put them back so nothing is lost.
          updateBulkQueries((cleaned + _bulkQueries.value).distinct())
          Toast.makeText(
              CoreApp.instance,
              CoreApp.instance.getString(R.string.error_create_file),
              Toast.LENGTH_LONG,
            )
            .show()
        }
        return@launch
      }
      setSelectedFile(if (cleaned.size == 1) "1 pasted song" else "${cleaned.size} pasted songs")
      YoutubeSearchWorker.startWorker()
    }
  }

  fun addKey(appName: String, key: String, onSuccess: () -> Unit = {}) {
    val trimmedName = appName.trim()
    val trimmedKey = key.trim()
    if (trimmedName.isEmpty() || trimmedKey.isEmpty() || _savingApiKey.value) return
    viewModelScope.launch {
      _savingApiKey.value = true
      _apiKeyError.value = null
      val failure =
        withContext(Dispatchers.IO) {
          try {
            APIs.verifyApiKey(trimmedKey)
            AppPrefsUtil.addKeyDetail(trimmedName, trimmedKey)
            null
          } catch (e: CancellationException) {
            throw e
          } catch (e: YoutubeApiException) {
            when (e.kind) {
              YoutubeApiErrorKind.BadKey ->
                "YouTube rejected this API key. Check that it is valid and YouTube Data API v3 is enabled."
              YoutubeApiErrorKind.Quota ->
                "This API key's daily YouTube quota is already exhausted."
              YoutubeApiErrorKind.RateLimited ->
                "YouTube rate-limited verification. Try again in a moment."
              YoutubeApiErrorKind.Network -> "Could not reach YouTube to verify this API key."
              YoutubeApiErrorKind.Other -> "Could not verify this API key with YouTube."
            }
          } catch (_: Exception) {
            "Could not verify this API key with YouTube."
          }
        }
      _savingApiKey.value = false
      if (failure == null) {
        onSuccess()
      } else {
        _apiKeyError.value = failure
      }
    }
  }

  fun deleteKey(key: String) {
    viewModelScope.launch(Dispatchers.IO) { AppPrefsUtil.deleteKeyDetail(key) }
  }

  fun deleteSong(song: SongDetail) {
    viewModelScope.launch(Dispatchers.IO) {
      // Files first: an import running now would otherwise add the song back.
      YoutubeSearchUtil.removeSongFromFiles(song.oldTitle)
      songs.delete(song)
    }
  }

  /** Puts back a song removed by [deleteSong] (the snackbar's undo). */
  fun restoreSong(song: SongDetail) {
    viewModelScope.launch(Dispatchers.IO) {
      songs.insertReplace(song)
      YoutubeSearchUtil.restoreSongToFiles(song)
    }
  }

  /** Writes the found songs to two JSON files and hands the links file to [onReady]. */
  fun prepareSharingFile(onReady: (File) -> Unit) {
    viewModelScope.launch(Dispatchers.IO) {
      val result = runCatching {
        val all = songs.getAllSorted()
        val links = StorageUtils.createFile("Videos", "video_links_final.json", true)
        val titles = StorageUtils.createFile("Videos", "video_titles_final.json", true)
        links.writeText(all.toJsonString())
        titles.writeText(all.map { it.title }.toJsonString())
        links
      }
        .onFailure { if (it is CancellationException) throw it }
      withContext(Dispatchers.Main) {
        result.fold(
          onSuccess = onReady,
          onFailure = {
            Toast.makeText(
                CoreApp.instance,
                CoreApp.instance.getString(R.string.error_create_file),
                Toast.LENGTH_LONG,
              )
              .show()
          },
        )
      }
    }
  }

  /**
   * Reads a picked JSON file and stores it for the search. It is either a list of video names, or a
   * links file exported earlier (a list of songs), whose found songs show up at once. Calls
   * [onInvalid] when the file is neither, unreadable, or empty.
   */
  fun onJsonPicked(uri: Uri, resolver: ContentResolver, onInvalid: () -> Unit) {
    runCatching {
      resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    viewModelScope.launch(Dispatchers.IO) {
      val json = runCatching {
        resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
      }
        .onFailure { if (it is CancellationException) throw it }
        .getOrNull()
      val names = runCatching { json?.toKotlinObject<ArrayList<String>>() }.getOrNull()
      val links =
        if (names == null) {
          runCatching { json?.let { linksJson.decodeFromString<ArrayList<SongDetail>>(it) } }
            .getOrNull()
        } else null
      if (json == null || (names.isNullOrEmpty() && links.isNullOrEmpty())) {
        withContext(Dispatchers.Main) { onInvalid() }
        return@launch
      }
      val stored = runCatching {
        if (links != null) {
          // The search merges this file in too, so the songs survive a reinstall of the list.
          YoutubeSearchUtil.writeVideoLinksFile(links.toJsonString())
          songs.upsert(links)
        } else {
          YoutubeSearchUtil.importVideoNames(json)
        }
      }
        .onFailure { if (it is CancellationException) throw it }
        .isSuccess
      if (!stored) {
        withContext(Dispatchers.Main) { onInvalid() }
        return@launch
      }
      val displayName = runCatching {
        uri.getFileNameFromUri(CoreApp.instance)
      }
        .onFailure { if (it is CancellationException) throw it }
        .getOrNull()
      setSelectedFile(displayName ?: uri.lastPathSegment)
    }
  }

  private fun setSelectedFile(name: String?) {
    _selectedFile.value = name
    savedStateHandle[KEY_SELECTED_FILE] = name
  }

  private fun capForSavedState(queries: List<String>): ArrayList<String> {
    val out = ArrayList<String>()
    var chars = 0
    for (q in queries) {
      if (chars + q.length > MAX_SAVED_QUERIES_CHARS) break
      out.add(q)
      chars += q.length
    }
    return out
  }

  private companion object {
    const val STOP_TIMEOUT_MILLIS = 5_000L
    const val KEY_SELECTED_FILE = "selected_file"
    const val KEY_BULK_QUERIES = "bulk_queries"
    const val KEY_BULK_DRAFT = "bulk_draft"
    const val MAX_SAVED_QUERIES_CHARS = 35_000
    const val MAX_SAVED_DRAFT_CHARS = 8_000

    /** Exported links files carry extra fields (such as localPath) the app does not keep. */
    val linksJson = Json { ignoreUnknownKeys = true }
  }
}
