package io.github.raghavsatyadev.support

object Constants {
  object Other {
    const val SPLASH_COUNTER: Long = 3000

    const val MEDIA_TYPE_JSON = "application/json; charset=utf-8"

    const val YOUTUBE_LINK = "https://www.youtube.com/watch?v="

    const val PRIVACY_POLICY_URL = "https://raghavsatyadev.github.io/projects/bys/privacy/"

    const val YOUTUBE_TERMS_URL = "https://www.youtube.com/t/terms"

    const val YOUTUBE_API_CONSOLE_URL =
      "https://console.cloud.google.com/apis/library/youtube.googleapis.com"
  }

  object DB {
    const val NAME = "bys_encrypted.db"
    const val PLAIN_NAME = "BYS"
    const val VERSION = 5
    const val MAX_EMPTY_SEARCHES = 3

    object Tables {
      const val SONG_DETAIL_TABLE = "song_detail"

      const val SONG_DETAIL_ID = "id"
      const val SONG_DETAIL_OLD_TITLE = "oldTitle"
      const val SONG_DETAIL_LINK = "link"
      const val SONG_DETAIL_PUBLISHED_AT = "publishedAt"
      const val SONG_DETAIL_EMPTY_SEARCH_COUNT = "emptySearchCount"

      const val SONG_REVIEW_TABLE = "song_review"
    }
  }

  object FileNames {
    const val PARENT_FOLDER_NAME = "Videos"
    const val VIDEO_NAMES = "video_names.json"
    const val VIDEO_LINKS = "video_links.json"
  }
}
