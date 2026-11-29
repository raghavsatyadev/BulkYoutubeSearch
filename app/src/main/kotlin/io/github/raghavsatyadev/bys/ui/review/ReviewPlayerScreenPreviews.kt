package io.github.raghavsatyadev.bys.ui.review

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.support.models.db.song_review.ReviewVerdict

@Preview(name = "Light - Comparing", showBackground = true)
@Composable
fun ReviewPlayerScreenLightPreview() {
  AppTheme {
    ReviewPlayerScreenContent(
      position = 3,
      total = 24,
      itemKey = "M83 - Midnight City",
      youtubeTitle = "Midnight City (Official Video) · M83",
      verdict = null,
      localTitle = "M83 - Midnight City",
      hasLocalVideo = true,
      bothPlaying = false,
      hasPrevious = true,
      hasNext = true,
      onBack = {},
      onPrevious = {},
      onNext = {},
      onMark = {},
      onPlayBoth = {},
      onPauseBoth = {},
    )
  }
}

@Preview(
  name = "Dark - Match Verdict",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ReviewPlayerScreenMatchedDarkPreview() {
  AppTheme {
    ReviewPlayerScreenContent(
      position = 1,
      total = 24,
      itemKey = "AURORA - Runaway",
      youtubeTitle = "Runaway · AURORA",
      verdict = ReviewVerdict.MATCH,
      localTitle = "AURORA - Runaway",
      hasLocalVideo = true,
      bothPlaying = true,
      hasPrevious = false,
      hasNext = true,
      onBack = {},
      onPrevious = {},
      onNext = {},
      onMark = {},
      onPlayBoth = {},
      onPauseBoth = {},
    )
  }
}

@Preview(name = "Missing Local Video", showBackground = true)
@Composable
fun ReviewPlayerScreenMissingLocalPreview() {
  AppTheme {
    ReviewPlayerScreenContent(
      position = 24,
      total = 24,
      itemKey = "The xx - Intro",
      youtubeTitle = "Intro (Live Session) · The xx",
      verdict = ReviewVerdict.MISMATCH,
      localTitle = "The xx - Intro",
      hasLocalVideo = false,
      bothPlaying = false,
      hasPrevious = true,
      hasNext = false,
      onBack = {},
      onPrevious = {},
      onNext = {},
      onMark = {},
      onPlayBoth = {},
      onPauseBoth = {},
    )
  }
}
