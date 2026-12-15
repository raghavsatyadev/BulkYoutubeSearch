@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.dashboard

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsSettingsSection
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveThemeSwitchRow
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.theme.AppTheme

/**
 * The top-bar settings menu: the dark-theme switch, the privacy policy, the YouTube Terms of
 * Service, where UMP says the user must be able to change it (for example in the EEA or UK) the ad
 * consent form, and in self-updating builds a manual update check.
 */
@Composable
fun PrivacyMenu(
  privacyOptionsRequired: Boolean,
  onPrivacyPolicy: () -> Unit,
  onYoutubeTerms: () -> Unit,
  onPrivacyOptions: () -> Unit,
  modifier: Modifier = Modifier,
  initiallyOpen: Boolean = false,
  themeMode: AppThemeMode = AppThemeMode.DARK,
  onThemeMode: (AppThemeMode) -> Unit = {},
  onReplayOnboarding: () -> Unit = {},
  showCheckForUpdates: Boolean = false,
  onCheckForUpdates: () -> Unit = {},
) {
  var open by remember { mutableStateOf(initiallyOpen) }
  var showDiagnostics by remember { mutableStateOf(false) }
  if (showDiagnostics) DiagnosticsDialog(onDismiss = { showDiagnostics = false })
  val label = stringResource(R.string.settings_and_privacy)
  Box(modifier) {
    IconTooltip(label) {
      IconButton(onClick = { open = true }, shapes = IconButtonDefaults.shapes()) {
        Icon(painterResource(R.drawable.ic_settings), contentDescription = label)
      }
    }
    DropdownMenu(
      expanded = open,
      onDismissRequest = { open = false },
      shape = MaterialTheme.shapes.large,
    ) {
      ExpressiveThemeSwitchRow(
        mode = themeMode,
        onModeChange = onThemeMode,
        title = stringResource(R.string.settings_appearance),
      )
      MenuItem(R.string.rerun_setup_guide) {
        open = false
        onReplayOnboarding()
      }
      MenuItem(R.string.diagnostics_and_logs) {
        open = false
        showDiagnostics = true
      }
      HorizontalDivider()
      MenuItem(R.string.privacy_policy) {
        open = false
        onPrivacyPolicy()
      }
      MenuItem(R.string.youtube_terms) {
        open = false
        onYoutubeTerms()
      }
      if (privacyOptionsRequired) {
        MenuItem(R.string.privacy_options) {
          open = false
          onPrivacyOptions()
        }
      }
      if (showCheckForUpdates) {
        MenuItem(R.string.check_for_updates) {
          open = false
          onCheckForUpdates()
        }
      }
    }
  }
}

@Composable
private fun DiagnosticsDialog(onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    text = { DiagnosticsSettingsSection() },
  )
}

@Composable
private fun MenuItem(@StringRes label: Int, onClick: () -> Unit) {
  DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = onClick)
}

@Preview(name = "Light - with privacy options", showBackground = true, heightDp = 320)
@Composable
private fun PrivacyMenuLightPreview() {
  AppTheme(darkTheme = false) {
    PrivacyMenu(
      privacyOptionsRequired = true,
      onPrivacyPolicy = {},
      onYoutubeTerms = {},
      onPrivacyOptions = {},
      initiallyOpen = true,
      themeMode = AppThemeMode.LIGHT,
      showCheckForUpdates = true,
    )
  }
}

@Preview(
  name = "Dark - no privacy options",
  showBackground = true,
  heightDp = 220,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PrivacyMenuDarkPreview() {
  AppTheme(darkTheme = true) {
    PrivacyMenu(
      privacyOptionsRequired = false,
      onPrivacyPolicy = {},
      onYoutubeTerms = {},
      onPrivacyOptions = {},
      initiallyOpen = true,
    )
  }
}
