package io.github.raghavsatyadev.bys.ui.dashboard

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.theme.AppTheme

@Preview(name = "Light - Populated", showBackground = true)
@Composable
fun DashboardScreenLightPreview() {
  AppTheme {
    DashboardScreenContent(
      foundCount = 412L,
      remainingCount = 38L,
      keysCount = 3,
      searching = false,
      reviewSummary = stringResource(R.string.reviewed_of, 128, 412),
      onSearch = {},
      onFoundSongs = {},
      onManageKeys = {},
      onReview = {},
    )
  }
}

@Preview(
  name = "Dark - Searching",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun DashboardScreenSearchingDarkPreview() {
  AppTheme {
    DashboardScreenContent(
      foundCount = 124L,
      remainingCount = 86L,
      keysCount = 2,
      searching = true,
      reviewSummary = stringResource(R.string.reviewed_of, 19, 124),
      onSearch = {},
      onFoundSongs = {},
      onManageKeys = {},
      onReview = {},
    )
  }
}

@Preview(name = "Empty", showBackground = true)
@Composable
fun DashboardScreenEmptyPreview() {
  AppTheme {
    DashboardScreenContent(
      foundCount = 0L,
      remainingCount = 0L,
      keysCount = 0,
      searching = false,
      reviewSummary = stringResource(R.string.reviewed_of, 0, 0),
      onSearch = {},
      onFoundSongs = {},
      onManageKeys = {},
      onReview = {},
    )
  }
}
