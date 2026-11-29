package io.github.raghavsatyadev.bys.ui.review

import android.net.Uri
import androidx.compose.runtime.Composable
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetail
import io.github.raghavsatyadev.support.models.db.song_review.ReviewVerdict
import io.github.raghavsatyadev.support.models.db.song_review.SongReview

internal const val PREVIEW_REVIEW_FOLDER_URI =
  "content://com.android.externalstorage.documents/tree/primary%3AMovies%2FBYS"

private fun previewSong(id: Int, title: String, artist: String, oldTitle: String) =
  SongDetail(
    id = id,
    artist = artist,
    title = title,
    link = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    oldTitle = oldTitle,
  )

private fun previewReview(oldTitle: String, verdict: ReviewVerdict, localPath: String = "") =
  SongReview(
    oldTitle = oldTitle,
    link = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    verdict = verdict,
    reviewedAt = 1_730_000_000_000L,
    localPath = localPath,
  )

internal val previewReviewItems =
  listOf(
    ReviewItem(
      song = previewSong(1, "Midnight City (Official Video)", "M83", "M83 - Midnight City"),
      review = null,
      local = LocalVideo(Uri.EMPTY, "/storage/emulated/0/Movies/BYS/M83 - Midnight City.mp4"),
    ),
    ReviewItem(
      song = previewSong(2, "Runaway", "AURORA", "AURORA - Runaway"),
      review =
        previewReview(
          "AURORA - Runaway",
          ReviewVerdict.MATCH,
          "/storage/emulated/0/Movies/BYS/AURORA - Runaway.mp4",
        ),
      local = LocalVideo(Uri.EMPTY, "/storage/emulated/0/Movies/BYS/AURORA - Runaway.mp4"),
    ),
    ReviewItem(
      song = previewSong(3, "Intro (Live Session)", "The xx", "The xx - Intro"),
      review = previewReview("The xx - Intro", ReviewVerdict.MISMATCH),
      local = null,
    ),
    ReviewItem(
      song = previewSong(4, "Breathe (Remix)", "Telepopmusik", "Telepopmusik - Breathe"),
      review = previewReview("Telepopmusik - Breathe", ReviewVerdict.REJECTED),
      local = LocalVideo(Uri.EMPTY, "/storage/emulated/0/Movies/BYS/Telepopmusik - Breathe.mp4"),
    ),
  )

@Composable
internal fun ReviewListPreviewHost(
  items: List<ReviewItem>?,
  filter: ReviewFilter,
  folderUri: String? = PREVIEW_REVIEW_FOLDER_URI,
  backupBlocked: Boolean = false,
) {
  AppTheme {
    ReviewListScreenContent(
      items = items,
      filter = filter,
      folderUri = folderUri,
      scanning = false,
      backupBlocked = backupBlocked,
      onFilterSelect = {},
      onBack = {},
      onPickFolder = {},
      onBackupNow = {},
      onExportReviews = {},
      onOpenItem = {},
    )
  }
}

@Composable
internal fun ReviewPlayerPreviewHost(
  position: Int,
  total: Int,
  itemKey: String,
  youtubeTitle: String,
  verdict: ReviewVerdict?,
  localTitle: String,
  hasLocalVideo: Boolean,
  bothPlaying: Boolean,
  hasPrevious: Boolean,
  hasNext: Boolean,
) {
  AppTheme {
    ReviewPlayerScreenContent(
      position = position,
      total = total,
      itemKey = itemKey,
      youtubeTitle = youtubeTitle,
      verdict = verdict,
      localTitle = localTitle,
      hasLocalVideo = hasLocalVideo,
      bothPlaying = bothPlaying,
      hasPrevious = hasPrevious,
      hasNext = hasNext,
      onBack = {},
      onPrevious = {},
      onNext = {},
      onMark = {},
      onPlayBoth = {},
      onPauseBoth = {},
    )
  }
}
