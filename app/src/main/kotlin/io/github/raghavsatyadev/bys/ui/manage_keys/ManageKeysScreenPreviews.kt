package io.github.raghavsatyadev.bys.ui.manage_keys

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.support.models.general.APIKeyDetail

private const val PREVIEW_NOW_MILLIS = 1_730_000_000_000L

private val sampleKeys =
  listOf(
    APIKeyDetail(appName = "Personal YouTube Project", key = "example-youtube-key-1", expiry = 0L),
    APIKeyDetail(
      appName = "Backup Quota Key",
      key = "example-youtube-key-2",
      expiry = PREVIEW_NOW_MILLIS - 3_600_000L,
    ),
    APIKeyDetail(appName = "Home Server Key", key = "example-youtube-key-3", expiry = 0L),
  )

@Preview(name = "Light - Populated", showBackground = true)
@Composable
fun ManageKeysScreenPopulatedLightPreview() {
  AppTheme {
    ManageKeysScreenContent(
      keys = sampleKeys,
      onBack = {},
      onCopyKey = {},
      onOpenAddDialog = {},
      onDismissAddDialog = {},
      onAddKey = { _, _ -> },
      onRequestDeleteKey = {},
      onDismissDeleteDialog = {},
      onConfirmDeleteKey = {},
      nowMillis = PREVIEW_NOW_MILLIS,
    )
  }
}

@Preview(
  name = "Dark - Populated",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun ManageKeysScreenPopulatedDarkPreview() {
  AppTheme {
    ManageKeysScreenContent(
      keys = sampleKeys,
      onBack = {},
      onCopyKey = {},
      onOpenAddDialog = {},
      onDismissAddDialog = {},
      onAddKey = { _, _ -> },
      onRequestDeleteKey = {},
      onDismissDeleteDialog = {},
      onConfirmDeleteKey = {},
      nowMillis = PREVIEW_NOW_MILLIS,
    )
  }
}

@Preview(name = "Empty", showBackground = true)
@Composable
fun ManageKeysScreenEmptyPreview() {
  AppTheme {
    ManageKeysScreenContent(
      keys = emptyList(),
      onBack = {},
      onCopyKey = {},
      onOpenAddDialog = {},
      onDismissAddDialog = {},
      onAddKey = { _, _ -> },
      onRequestDeleteKey = {},
      onDismissDeleteDialog = {},
      onConfirmDeleteKey = {},
      nowMillis = PREVIEW_NOW_MILLIS,
    )
  }
}

@Preview(name = "Add Key Dialog", showBackground = true)
@Composable
fun ManageKeysScreenAddDialogPreview() {
  AppTheme {
    ManageKeysScreenContent(
      keys = sampleKeys,
      onBack = {},
      onCopyKey = {},
      onOpenAddDialog = {},
      onDismissAddDialog = {},
      onAddKey = { _, _ -> },
      onRequestDeleteKey = {},
      onDismissDeleteDialog = {},
      onConfirmDeleteKey = {},
      showAddDialog = true,
      nowMillis = PREVIEW_NOW_MILLIS,
    )
  }
}
