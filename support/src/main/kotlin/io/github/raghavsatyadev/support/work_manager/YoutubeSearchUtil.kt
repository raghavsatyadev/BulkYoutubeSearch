package io.github.raghavsatyadev.support.work_manager

import io.github.raghavsatyadev.support.AppLog
import io.github.raghavsatyadev.support.BuildConfig
import io.github.raghavsatyadev.support.Constants
import io.github.raghavsatyadev.support.Constants.Other.YOUTUBE_LINK
import io.github.raghavsatyadev.support.StorageUtils
import io.github.raghavsatyadev.support.extensions.AppExtensions.kotlinFileName
import io.github.raghavsatyadev.support.extensions.Randoms
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toJsonString
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toKotlinObject
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetail
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetailDataUtil
import io.github.raghavsatyadev.support.models.db.song_detail.SongRetrievalMode
import io.github.raghavsatyadev.support.models.general.APIKeyDetail
import io.github.raghavsatyadev.support.models.general.YoutubeSearchData
import io.github.raghavsatyadev.support.networking.APIs
import io.github.raghavsatyadev.support.networking.YoutubeApiErrorKind
import io.github.raghavsatyadev.support.networking.YoutubeApiException
import io.github.raghavsatyadev.support.preferences.AppPrefsUtil
import java.io.File
import java.io.FileWriter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray

enum class SearchStopReason {
  COMPLETED,
  NO_KEYS,
  QUOTA_EXHAUSTED,
  BAD_KEY,
  RATE_LIMITED,
  NETWORK_ERROR,
  SERVICE_ERROR,
}

object YoutubeSearchUtil {
  private val searchMutex = Mutex()
  private val filesMutex = Mutex()

  private val parentFile =
    StorageUtils.getFileWithoutCreating(Constants.FileNames.PARENT_FOLDER_NAME)
  private val readerFile = File(parentFile, Constants.FileNames.VIDEO_NAMES)
  private val resultFile = File(parentFile, Constants.FileNames.VIDEO_LINKS)

  suspend fun searchVideos(): SearchStopReason = searchMutex.withLock {
    val (isDataSetupCorrectly, remainingSongs) = setupData()
    if (!isDataSetupCorrectly) return@withLock SearchStopReason.COMPLETED
    if (remainingSongs.isEmpty()) return@withLock SearchStopReason.COMPLETED

    val keys = loadAvailableApiKeys()
    if (keys.isEmpty()) {
      val hasAnyKey = AppPrefsUtil.getKeyDetails().first().isNotEmpty()
      return@withLock if (hasAnyKey) SearchStopReason.QUOTA_EXHAUSTED else SearchStopReason.NO_KEYS
    }

    processTitles(remainingSongs, keys)
  }

  private suspend fun processTitles(
    remainingSongs: ArrayList<SongDetail>,
    keys: MutableList<APIKeyDetail>,
  ): SearchStopReason {
    var sawQuotaExhausted = false
    var sawBadKey = false
    var sawOtherError = false

    for (oldSongDetail in remainingSongs) {
      currentCoroutineContext().ensureActive()
      while (true) {
        if (keys.isEmpty()) {
          return if (sawBadKey && !sawQuotaExhausted) SearchStopReason.BAD_KEY
          else SearchStopReason.QUOTA_EXHAUSTED
        }
        val currentKeyDetail = Randoms.selectRandomElement(*keys.toTypedArray())
        try {
          val searchData = APIs.searchYoutube(oldSongDetail.oldTitle, currentKeyDetail.key)
          val songDetail = buildSongDetailObject(searchData, oldSongDetail)
          if (songDetail != null) {
            handleYoutubeResult(songDetail)
          } else {
            SongDetailDataUtil.getInstance().incrementEmptySearchCount(oldSongDetail.id)
          }
          break
        } catch (e: CancellationException) {
          throw e
        } catch (e: YoutubeApiException) {
          when (e.kind) {
            YoutubeApiErrorKind.Quota -> {
              sawQuotaExhausted = true
              AppPrefsUtil.saveKeyDetail(currentKeyDetail, System.currentTimeMillis())
              keys.remove(currentKeyDetail)
            }
            YoutubeApiErrorKind.BadKey -> {
              sawBadKey = true
              keys.remove(currentKeyDetail)
            }
            YoutubeApiErrorKind.Network -> return SearchStopReason.NETWORK_ERROR
            YoutubeApiErrorKind.RateLimited -> return SearchStopReason.RATE_LIMITED
            YoutubeApiErrorKind.Other -> {
              sawOtherError = true
              break
            }
          }
        } catch (e: Exception) {
          currentCoroutineContext().ensureActive()
          AppLog.loge(false, kotlinFileName, "searchVideos", e, Exception())
          sawOtherError = true
          break
        }
      }
    }
    return if (sawOtherError) SearchStopReason.SERVICE_ERROR else SearchStopReason.COMPLETED
  }

  private suspend fun handleYoutubeResult(songDetail: SongDetail) {
    AppLog.loge(
      true,
      kotlinFileName,
      "searchVideos",
      "Title: ${songDetail.oldTitle}\nVideo: ${songDetail.link}",
      Exception(),
    )
    SongDetailDataUtil.getInstance().update(songDetail)
  }

  suspend fun setupData(): Pair<Boolean, ArrayList<SongDetail>> {
    val remainingTitles =
      withContext(Dispatchers.IO) {
        filesMutex.withLock {
          importFilesLocked()
          SongDetailDataUtil.getInstance().getAllSorted(SongRetrievalMode.NOT_FOUND)
        }
      }

    return true to remainingTitles
  }

  /** Copies the songs in the import files into the database. Call with [filesMutex] held. */
  private suspend fun importFilesLocked() {
    val videoTitles = ArrayList<String>()
    val oldVideoData = ArrayList<SongDetail>()

    if (readerFile.exists()) {
      videoTitles.addAll(readerFile.readFile())
    }
    if (resultFile.exists()) {
      oldVideoData.addAll(resultFile.readFile())
    }
    videoTitles.forEach { videoTitle ->
      if (oldVideoData.find { data -> data.oldTitle == videoTitle } == null) {
        oldVideoData.add(SongDetail(oldTitle = videoTitle))
      }
    }
    oldVideoData.sortBy { detail -> detail.oldTitle.lowercase() }
    SongDetailDataUtil.getInstance().upsert(oldVideoData)
  }

  /**
   * Replaces the video names JSON file and imports it at once, under one lock: the search may wait
   * for a network, and a second list would overwrite this file before then.
   */
  suspend fun importVideoNames(json: String) {
    withContext(Dispatchers.IO) {
      filesMutex.withLock {
        StorageUtils.createFile(
            Constants.FileNames.PARENT_FOLDER_NAME,
            Constants.FileNames.VIDEO_NAMES,
            true,
          )
          .writeText(json)
        importFilesLocked()
      }
    }
  }

  /** Replaces the video links JSON file under the shared files lock. */
  suspend fun writeVideoLinksFile(json: String) {
    withContext(Dispatchers.IO) {
      filesMutex.withLock {
        StorageUtils.createFile(
            Constants.FileNames.PARENT_FOLDER_NAME,
            Constants.FileNames.VIDEO_LINKS,
            true,
          )
          .writeText(json)
      }
    }
  }

  /** Removes a deleted song from the import JSON files so it is not re-imported on restart. */
  suspend fun removeSongFromFiles(oldTitle: String) {
    withContext(Dispatchers.IO) {
      filesMutex.withLock {
        if (readerFile.exists()) {
          val titles = readerFile.readFile<String>()
          if (titles.removeAll { it == oldTitle }) {
            runCatching { readerFile.writeText(titles.toJsonString()) }
          }
        }
        if (resultFile.exists()) {
          val details = resultFile.readFile<SongDetail>()
          if (details.removeAll { it.oldTitle == oldTitle }) {
            runCatching { resultFile.writeText(details.toJsonString()) }
          }
        }
      }
    }
  }

  /** Restores an undone song deletion back into the import JSON files if those files exist. */
  suspend fun restoreSongToFiles(songDetail: SongDetail) {
    withContext(Dispatchers.IO) {
      filesMutex.withLock {
        if (readerFile.exists()) {
          val titles = readerFile.readFile<String>()
          if (songDetail.oldTitle !in titles) {
            titles.add(songDetail.oldTitle)
            runCatching { readerFile.writeText(titles.toJsonString()) }
          }
        }
        if (resultFile.exists()) {
          val details = resultFile.readFile<SongDetail>()
          if (details.none { it.oldTitle == songDetail.oldTitle }) {
            details.add(songDetail)
            runCatching { resultFile.writeText(details.toJsonString()) }
          }
        }
      }
    }
  }

  /**
   * Fills in the release date of found songs saved before dates were stored. One `videos` call
   * covers 50 songs and costs one quota unit, so a full library takes a handful of calls. Returns
   * true if all missing songs were updated (or none were missing).
   */
  suspend fun backfillReleaseDates(): Boolean {
    val missing =
      SongDetailDataUtil.getInstance().getAllSorted(SongRetrievalMode.FOUND).filter {
        it.publishedAt.isEmpty() && it.link.startsWith(YOUTUBE_LINK)
      }
    if (missing.isEmpty()) return true
    val keys = loadAvailableApiKeys()
    if (keys.isEmpty()) return false
    for (chunk in missing.chunked(VIDEOS_PER_CALL)) {
      val dates =
        fetchPublishDates(chunk.map { it.link.removePrefix(YOUTUBE_LINK) }, keys) ?: return false
      val updated = chunk.mapNotNull { song ->
        dates[song.link.removePrefix(YOUTUBE_LINK)]?.let { song.apply { publishedAt = it } }
      }
      if (updated.isNotEmpty()) SongDetailDataUtil.getInstance().update(updated)
    }
    return true
  }

  private suspend fun fetchPublishDates(
    videoIds: List<String>,
    keys: MutableList<APIKeyDetail>,
  ): Map<String, String>? {
    while (keys.isNotEmpty()) {
      val keyDetail = Randoms.selectRandomElement(*keys.toTypedArray())
      try {
        return APIs.videoPublishDates(videoIds, keyDetail.key)
      } catch (e: CancellationException) {
        throw e
      } catch (e: YoutubeApiException) {
        when (e.kind) {
          YoutubeApiErrorKind.Quota -> {
            AppPrefsUtil.saveKeyDetail(keyDetail, System.currentTimeMillis())
            keys.remove(keyDetail)
          }
          YoutubeApiErrorKind.BadKey -> keys.remove(keyDetail)
          else -> return null
        }
      } catch (_: Exception) {
        return null
      }
    }
    return null
  }

  private const val VIDEOS_PER_CALL = 50

  /** Stores the bundled keys on a fresh install, so a search can be started. */
  suspend fun seedBuiltInKeys() {
    loadAvailableApiKeys()
  }

  private suspend fun loadAvailableApiKeys(): ArrayList<APIKeyDetail> {
    val available = AppPrefsUtil.getNonExpiredKeyDetails()
    return available.ifEmpty { buildKeysFromJson() }
  }

  private suspend fun buildKeysFromJson(): ArrayList<APIKeyDetail> {
    val keyJSONString = BuildConfig.youtube_api_keys
    val jsonKeyDetails = JSONArray(keyJSONString)
    val apiKeyDetails = ArrayList<APIKeyDetail>()
    for (i in 0 until jsonKeyDetails.length()) {
      val keyDetail = jsonKeyDetails.getJSONObject(i)
      val key = keyDetail.getString("key")
      val appName = keyDetail.getString("name")
      // Seed with expiry = 0L so freshly seeded built-in keys are immediately usable.
      apiKeyDetails.add(APIKeyDetail(appName, key, 0L))
    }
    return AppPrefsUtil.seedBuiltInKeys(apiKeyDetails)
  }

  private fun buildSongDetailObject(
    searchData: YoutubeSearchData,
    oldSongDetail: SongDetail,
  ): SongDetail? {
    val items = searchData.items.filter { it.id.videoId.isNotEmpty() }

    if (items.isEmpty()) {
      val e = Exception("No videos found for query: ${oldSongDetail.oldTitle}")
      AppLog.loge(false, kotlinFileName, "searchYouTube", e, e)
      return null
    } else {
      val video = items[0]
      val videoLink = "$YOUTUBE_LINK${video.id.videoId}"
      val videoTitle = video.snippet.title
      val description = video.snippet.description
      val artist = video.snippet.channelTitle
      val thumbnailHigh = video.snippet.thumbnails.high.url
      val thumbnailLow = video.snippet.thumbnails.default.url

      with(oldSongDetail) {
        this.link = videoLink
        this.title = videoTitle
        this.description = description
        this.artist = artist
        this.thumbnailHigh = thumbnailHigh
        this.thumbnailLow = thumbnailLow
        this.publishedAt = video.snippet.publishedAt
        this.emptySearchCount = 0
      }

      return oldSongDetail
    }
  }

  private inline fun <reified T> File.readFile(): ArrayList<T> {
    try {
      if (!exists()) {
        createNewFile()
        FileWriter(this).use { writer -> writer.write("[]") }
      }

      val readStringFromFile = readText()
      if (readStringFromFile.isEmpty()) {
        return ArrayList()
      }
      return readStringFromFile.toKotlinObject()
    } catch (e: Exception) {
      // Also covers a malformed or half-written file, which must not crash the app on start.
      AppLog.loge(false, this@YoutubeSearchUtil.kotlinFileName, "getVideoTitles", e, Exception())
    }
    return ArrayList()
  }
}
