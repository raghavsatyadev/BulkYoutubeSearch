package io.github.raghavsatyadev.bys.ui.search

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.bys.ui.theme.AppTheme

@Preview(name = "Light - Initial", showBackground = true)
@Composable
fun SearchScreenInitialLightPreview() {
  AppTheme {
    SearchScreenContent(
      selectedFile = null,
      remainingCount = 0L,
      keysCount = 0,
      oneTimeRunning = false,
      periodicRunning = false,
      invalidFileDialogVisible = false,
      onBack = {},
      onSelectFile = {},
      onSearch = {},
      onManageKeys = {},
      onShareResults = {},
      onDismissInvalidFile = {},
    )
  }
}

@Preview(name = "Light - Ready to Search", showBackground = true)
@Composable
fun SearchScreenReadyPreview() {
  AppTheme {
    SearchScreenContent(
      selectedFile = "roadtrip_playlist.json",
      remainingCount = 24L,
      keysCount = 2,
      oneTimeRunning = false,
      periodicRunning = false,
      invalidFileDialogVisible = false,
      onBack = {},
      onSelectFile = {},
      onSearch = {},
      onManageKeys = {},
      onShareResults = {},
      onDismissInvalidFile = {},
    )
  }
}

@Preview(
  name = "Dark - Searching",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun SearchScreenSearchingDarkPreview() {
  AppTheme {
    SearchScreenContent(
      selectedFile = "wishlist_2026.json",
      remainingCount = 42L,
      keysCount = 3,
      oneTimeRunning = true,
      periodicRunning = true,
      invalidFileDialogVisible = false,
      onBack = {},
      onSelectFile = {},
      onSearch = {},
      onManageKeys = {},
      onShareResults = {},
      onDismissInvalidFile = {},
    )
  }
}

@Preview(name = "Invalid File Dialog", showBackground = true)
@Composable
fun SearchScreenInvalidFileDialogPreview() {
  AppTheme {
    SearchScreenContent(
      selectedFile = null,
      remainingCount = 10L,
      keysCount = 1,
      oneTimeRunning = false,
      periodicRunning = false,
      invalidFileDialogVisible = true,
      onBack = {},
      onSelectFile = {},
      onSearch = {},
      onManageKeys = {},
      onShareResults = {},
      onDismissInvalidFile = {},
    )
  }
}
