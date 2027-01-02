package io.github.raghavsatyadev.support.networking

import androidx.core.text.HtmlCompat
import io.github.raghavsatyadev.support.AppLog
import io.github.raghavsatyadev.support.extensions.AppExtensions.kotlinFileName
import io.github.raghavsatyadev.support.models.general.YoutubeError
import io.github.raghavsatyadev.support.models.general.YoutubeSearchData
import io.github.raghavsatyadev.support.models.general.YoutubeVideoList
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import java.io.IOException
import java.net.URLEncoder
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

enum class YoutubeApiErrorKind {
  Quota,
  RateLimited,
  BadKey,
  Network,
  Other,
}

class YoutubeApiException(val kind: YoutubeApiErrorKind, val reason: String? = null) :
  Exception(reason ?: kind.name)

object APIs {

  // Lenient parser for YouTube error bodies.
  private val errorJson = Json { ignoreUnknownKeys = true }

  // region Youtube
  private var YOUTUBE_SEARCH_URL =
    "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&q="

  suspend fun searchYoutube(query: String, key: String): YoutubeSearchData {
    return try {
      val response = KtorUtil.httpClient.get(getYoutubeSearchURL(query, key))
      response.body<YoutubeSearchData>()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw classifyAndLog("searchYoutube", e)
    }
  }

  private const val YOUTUBE_VIDEOS_URL =
    "https://www.googleapis.com/youtube/v3/videos?part=snippet&fields=items(id,snippet(publishedAt))"

  private const val YOUTUBE_VERIFY_URL =
    "https://www.googleapis.com/youtube/v3/i18nLanguages?part=snippet&fields=items(id)"

  /** Lightweight 1-unit test call verifying that [key] is accepted by YouTube Data API v3. */
  suspend fun verifyApiKey(key: String) {
    val trimmed = key.trim()
    if (trimmed.isEmpty()) throw YoutubeApiException(YoutubeApiErrorKind.BadKey)
    try {
      val encoded = URLEncoder.encode(trimmed, "UTF-8")
      KtorUtil.httpClient.get("$YOUTUBE_VERIFY_URL&key=$encoded")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw classifyAndLog("verifyApiKey", e)
    }
  }

  /** Release dates for up to 50 video ids, keyed by id. */
  suspend fun videoPublishDates(videoIds: List<String>, key: String): Map<String, String> {
    return try {
      val encodedIds =
        videoIds.joinToString(",") { URLEncoder.encode(it, Charsets.UTF_8.displayName()) }
      val encodedKey = URLEncoder.encode(key.trim(), Charsets.UTF_8.displayName())
      val response = KtorUtil.httpClient.get("$YOUTUBE_VIDEOS_URL&id=$encodedIds&key=$encodedKey")
      response.body<YoutubeVideoList>().items.associate { it.id to it.snippet.publishedAt }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw classifyAndLog("videoPublishDates", e)
    }
  }

  private suspend fun classifyAndLog(tag: String, e: Exception): YoutubeApiException {
    if (e is ResponseException) {
      val status = e.response.status.value
      val bodyText =
        try {
          e.response.bodyAsText()
        } catch (ce: CancellationException) {
          throw ce
        } catch (_: Exception) {
          null
        }
      val parsed = bodyText?.let { text ->
        runCatching { errorJson.decodeFromString<YoutubeError>(text) }.getOrNull()
      }
      val reason = parsed?.error?.errors?.firstOrNull()?.reason?.takeIf { it.isNotEmpty() }
      val message = parsed?.error?.message.orEmpty()
      val kind =
        when {
          reason == "quotaExceeded" || reason == "dailyLimitExceeded" -> YoutubeApiErrorKind.Quota
          reason == "rateLimitExceeded" || reason == "userRateLimitExceeded" || status == 429 ->
            YoutubeApiErrorKind.RateLimited
          reason == "keyInvalid" ||
            reason == "keyExpired" ||
            reason == "accessNotConfigured" ||
            reason == "ipRefererBlocked" ||
            status == 401 ||
            status == 403 ||
            (status == 400 && message.contains("API key", ignoreCase = true)) ->
            YoutubeApiErrorKind.BadKey
          else -> YoutubeApiErrorKind.Other
        }
      // Log only status/kind/reason; never log e.message which contains the request URL and API
      // key.
      AppLog.loge(
        true,
        kotlinFileName,
        tag,
        "HTTP $status ($kind: ${reason.orEmpty()})",
        Exception(),
      )
      return YoutubeApiException(kind, reason)
    }

    if (e is IOException || e is HttpRequestTimeoutException) {
      AppLog.loge(true, kotlinFileName, tag, "Network error (${e::class.simpleName})", Exception())
      return YoutubeApiException(YoutubeApiErrorKind.Network)
    }

    // The cause names the JSON field that failed. Its message can quote the reply, never the URL.
    val detail = e.cause?.message?.lineSequence()?.firstOrNull().orEmpty().take(200)
    AppLog.loge(
      true,
      kotlinFileName,
      tag,
      "Request error (${e::class.simpleName}: $detail)",
      Exception(),
    )
    return YoutubeApiException(YoutubeApiErrorKind.Other)
  }

  private fun getYoutubeSearchURL(query: String, key: String): String {
    val encodedQuery =
      URLEncoder.encode(
        HtmlCompat.fromHtml(query, HtmlCompat.FROM_HTML_MODE_LEGACY).toString(),
        Charsets.UTF_8.displayName(),
      )
    val encodedKey = URLEncoder.encode(key.trim(), Charsets.UTF_8.displayName())
    return "$YOUTUBE_SEARCH_URL$encodedQuery&key=$encodedKey"
  }
  // endregion
}
