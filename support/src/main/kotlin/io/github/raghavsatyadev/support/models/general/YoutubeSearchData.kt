package io.github.raghavsatyadev.support.models.general

import androidx.annotation.Keep
import kotlinx.serialization.Serializable

/**
 * The `search` endpoint, limited to the fields the app reads. YouTube can leave out or add fields,
 * so everything has a default and unknown fields are ignored.
 */
@Keep @Serializable data class YoutubeSearchData(val items: List<Item> = emptyList())

@Keep @Serializable data class Item(val id: Id = Id(), val snippet: Snippet = Snippet())

@Keep @Serializable data class Id(val videoId: String = "")

@Keep
@Serializable
data class Snippet(
  val publishedAt: String = "",
  val title: String = "",
  val description: String = "",
  val thumbnails: Thumbnails = Thumbnails(),
  val channelTitle: String = "",
)

@Keep
@Serializable
data class Thumbnails(val default: Thumbnail = Thumbnail(), val high: Thumbnail = Thumbnail())

@Keep @Serializable data class Thumbnail(val url: String = "")

/** The `videos` endpoint, trimmed by `fields` to ids and release dates. */
@Keep @Serializable data class YoutubeVideoList(var items: List<VideoItem> = emptyList())

@Keep @Serializable data class VideoItem(var id: String, var snippet: VideoSnippet = VideoSnippet())

@Keep @Serializable data class VideoSnippet(var publishedAt: String = "")
