package io.github.raghavsatyadev.bys.ui.review

import android.content.res.Configuration
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetail
import io.github.raghavsatyadev.support.models.db.song_review.ReviewVerdict
import io.github.raghavsatyadev.support.models.db.song_review.SongReview

private fun sampleSong(id: Int, title: String, artist: String, oldTitle: String) =
  SongDetail(
    id = id,
    artist = artist,
    title = title,
    link = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    oldTitle = oldTitle,
  )

private fun sampleReview(oldTitle: String, verdict: ReviewVerdict, localPath: String = "") =
  SongReview(
    oldTitle = oldTitle,
    link = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    verdict = verdict,
    reviewedAt = 1_730_000_000_000L,
    localPath = localPath,
  )

private val sampleReviewItems =
  listOf(
    ReviewItem(
      song = sampleSong(1, "Midnight City (Official Video)", "M83", "M83 - Midnight City"),
      review = null,
      local = LocalVideo(Uri.EMPTY, "/storage/emulated/0/Movies/BYS/M83 - Midnight City.mp4"),
    ),
    ReviewItem(
      song = sampleSong(2, "Runaway", "AURORA", "AURORA - Runaway"),
      review =
        sampleReview(
          "AURORA - Runaway",
          ReviewVerdict.MATCH,
          "/storage/emulated/0/Movies/BYS/AURORA - Runaway.mp4",
        ),
      local = LocalVideo(Uri.EMPTY, "/storage/emulated/0/Movies/BYS/AURORA - Runaway.mp4"),
    ),
    ReviewItem(
      song = sampleSong(3, "Intro (Live Session)", "The xx", "The xx - Intro"),
      review = sampleReview("The xx - Intro", ReviewVerdict.MISMATCH),
      local = null,
    ),
    ReviewItem(
      song = sampleSong(4, "Breathe (Remix)", "Telepopmusik", "Telepopmusik - Breathe"),
      review = sampleReview("Telepopmusik - Breathe", ReviewVerdict.REJECTED),
      local = LocalVideo(Uri.EMPTY, "/storage/emulated/0/Movies/BYS/Telepopmusik - Breathe.mp4"),
    ),
  )

@Preview(name = "Light - All Items", showBackground = true)
@Composable
fun ReviewListScreenAllLightPreview() {
  AppTheme {
    ReviewListScreenContent(
      items = sampleReviewItems,
      filter = ReviewFilter.ALL,
      folderUri = "content://com.android.externalstorage.documents/tree/primary%3AMovies%2FBYS",
      scanning = false,
      backupBlocked = false,
      onFilterSelect = {},
      onBack = {},
      onPickFolder = {},
      onBackupNow = {},
      onExportReviews = {},
      onOpenItem = {},
    )
  }
}

@Preview(
  name = "Dark - Backup Warning",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ReviewListScreenDarkWarningPreview() {
  AppTheme {
    ReviewListScreenContent(
      items = sampleReviewItems,
      filter = ReviewFilter.NOT_REVIEWED,
      folderUri = "content://com.android.externalstorage.documents/tree/primary%3AMovies%2FBYS",
      scanning = false,
      backupBlocked = true,
      onFilterSelect = {},
      onBack = {},
      onPickFolder = {},
      onBackupNow = {},
      onExportReviews = {},
      onOpenItem = {},
    )
  }
}

@Preview(name = "Pick Folder Prompt", showBackground = true)
@Composable
fun ReviewListScreenPickFolderPreview() {
  AppTheme {
    ReviewListScreenContent(
      items = sampleReviewItems,
      filter = ReviewFilter.NOT_REVIEWED,
      folderUri = "",
      scanning = false,
      backupBlocked = false,
      onFilterSelect = {},
      onBack = {},
      onPickFolder = {},
      onBackupNow = {},
      onExportReviews = {},
      onOpenItem = {},
    )
  }
}

@Preview(name = "Empty Filter", showBackground = true)
@Composable
fun ReviewListScreenEmptyFilterPreview() {
  AppTheme {
    ReviewListScreenContent(
      items = sampleReviewItems.take(1),
      filter = ReviewFilter.MATCH,
      folderUri = "content://com.android.externalstorage.documents/tree/primary%3AMovies%2FBYS",
      scanning = false,
      backupBlocked = false,
      onFilterSelect = {},
      onBack = {},
      onPickFolder = {},
      onBackupNow = {},
      onExportReviews = {},
      onOpenItem = {},
    )
  }
}
