package io.github.raghavsatyadev.support.work_manager

import io.github.raghavsatyadev.support.AppLog
import io.github.raghavsatyadev.support.BuildConfig
import io.github.raghavsatyadev.support.Constants
import io.github.raghavsatyadev.support.Constants.Other.YOUTUBE_LINK
import io.github.raghavsatyadev.support.StorageUtils
import io.github.raghavsatyadev.support.extensions.AppExtensions.kotlinFileName
import io.github.raghavsatyadev.support.extensions.Randoms
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toKotlinObject
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetail
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetailDataUtil
import io.github.raghavsatyadev.support.models.db.song_detail.SongRetrievalMode
import io.github.raghavsatyadev.support.models.general.APIKeyDetail
import io.github.raghavsatyadev.support.models.general.YoutubeSearchData
import io.github.raghavsatyadev.support.networking.APIs
import io.github.raghavsatyadev.support.preferences.AppPrefsUtil
import java.io.File
import java.io.FileWriter
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import org.json.JSONArray

object YoutubeSearchUtil {
  @Volatile private var apiKeys: ArrayList<APIKeyDetail> = ArrayList()

  private val parentFile =
    StorageUtils.getFileWithoutCreating(Constants.FileNames.PARENT_FOLDER_NAME)
  private val readerFile = File(parentFile, Constants.FileNames.VIDEO_NAMES)
  private val resultFile = File(parentFile, Constants.FileNames.VIDEO_LINKS)

  suspend fun searchVideos(): Boolean {
    val (isDataSetupCorrectly, remainingSongs) = setupData()

    if (isDataSetupCorrectly) {
      processTitles(remainingSongs)
      return SongDetailDataUtil.getInstance().getCountLive(SongRetrievalMode.NOT_FOUND).first() ==
        0L
    } else {
      return false
    }
  }

  private suspend fun processTitles(remainingSongs: ArrayList<SongDetail>) {
    for (oldSongDetail in remainingSongs) {
      try {
        val response = searchYoutubeForVideo(oldSongDetail)
        val songDetail = response.second
        if (response.first) {
          if (songDetail != null) {
            handleYoutubeResult(songDetail)
          }
        } else {
          break
        }
      } catch (e: Exception) {
        // A stopped worker must stop here, not move on to the next title.
        currentCoroutineContext().ensureActive()
        AppLog.loge(false, kotlinFileName, "searchVideos", e, Exception())
        break
      }
    }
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

    setupAPIKeys()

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

    val remainingTitles = SongDetailDataUtil.getInstance().getAllSorted(SongRetrievalMode.NOT_FOUND)

    return true to remainingTitles
  }

  /**
   * Fills in the release date of found songs saved before dates were stored. One `videos` call
   * covers 50 songs and costs one quota unit, so a full library takes a handful of calls.
   */
  suspend fun backfillReleaseDates() {
    val missing =
      SongDetailDataUtil.getInstance().getAllSorted(SongRetrievalMode.FOUND).filter {
        it.publishedAt.isEmpty() && it.link.startsWith(YOUTUBE_LINK)
      }
    if (missing.isEmpty()) return
    val keys = loadAvailableApiKeys()
    for (chunk in missing.chunked(VIDEOS_PER_CALL)) {
      val dates =
        fetchPublishDates(chunk.map { it.link.removePrefix(YOUTUBE_LINK) }, keys) ?: return
      val updated = chunk.mapNotNull { song ->
        dates[song.link.removePrefix(YOUTUBE_LINK)]?.let { song.apply { publishedAt = it } }
      }
      if (updated.isNotEmpty()) SongDetailDataUtil.getInstance().update(updated)
    }
  }

  private suspend fun fetchPublishDates(
    videoIds: List<String>,
    keys: MutableList<APIKeyDetail>,
  ): Map<String, String>? {
    if (keys.isEmpty()) return null
    val keyDetail = Randoms.selectRandomElement(*keys.toTypedArray())
    return try {
      APIs.videoPublishDates(videoIds, keyDetail.key)
    } catch (e: Exception) {
      if (e.isQuotaSpent()) {
        AppPrefsUtil.saveKeyDetail(keyDetail, System.currentTimeMillis())
        keys.remove(keyDetail)
        fetchPublishDates(videoIds, keys)
      } else {
        null
      }
    }
  }

  private const val VIDEOS_PER_CALL = 50

  private suspend fun setupAPIKeys() {
    apiKeys = loadAvailableApiKeys()
  }

  private suspend fun loadAvailableApiKeys(): ArrayList<APIKeyDetail> {
    val available = AppPrefsUtil.getNonExpiredKeyDetails()
    return available.ifEmpty { buildKeysFromJson() }
  }

  private suspend fun buildKeysFromJson(): java.util.ArrayList<APIKeyDetail> {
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
    // Keep user-added keys stored alongside the built-in ones.
    val userKeyDetails =
      AppPrefsUtil.getKeyDetails().first().filter { stored ->
        apiKeyDetails.none { it.key == stored.key }
      }
    AppPrefsUtil.saveAllKeyDetail(ArrayList(apiKeyDetails + userKeyDetails))
    return apiKeyDetails
  }

  /** YouTube reports a spent daily quota under either reason. */
  private fun Exception.isQuotaSpent(): Boolean =
    message == "quotaExceeded" || message == "dailyLimitExceeded"

  private suspend fun searchYoutubeForVideo(oldSongDetail: SongDetail): Pair<Boolean, SongDetail?> {
    if (apiKeys.isEmpty()) {
      return false to null
    } else {
      val currentKeyDetail = Randoms.selectRandomElement(*apiKeys.toTypedArray())
      val currentAPIKey = currentKeyDetail.key
      try {
        val searchData = APIs.searchYoutube(oldSongDetail.oldTitle, currentAPIKey)

        return buildSongDetailObject(searchData, oldSongDetail)
      } catch (e: Exception) {
        currentCoroutineContext().ensureActive()
        if (e.isQuotaSpent()) {
          AppPrefsUtil.saveKeyDetail(currentKeyDetail, System.currentTimeMillis())
          apiKeys.remove(currentKeyDetail)
          return searchYoutubeForVideo(oldSongDetail)
        } else {
          return true to null
        }
      }
    }
  }

  private fun buildSongDetailObject(
    searchData: YoutubeSearchData,
    oldSongDetail: SongDetail,
  ): Pair<Boolean, SongDetail?> {
    val items = searchData.items

    if (items.isEmpty()) {
      val e = Exception("No videos found for query: ${oldSongDetail.oldTitle}")
      AppLog.loge(false, kotlinFileName, "searchYouTube", e, e)
      return true to null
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
      }

      return true to oldSongDetail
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
