@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.raghavsatyadev.bys.ui.dashboard

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.github.raghavsatyadev.appkit.components.EcosystemApps
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.components.RelatedAppsSection
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsDialog
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyDivider
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyRadio
import io.github.raghavsatyadev.appkit.energy.EnergyThemeSwitchRow
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.components.BorealisDropdownMenu
import io.github.raghavsatyadev.bys.ui.onboarding.BulkResultAction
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
  resultAction: BulkResultAction = BulkResultAction.IN_APP_PLAYER,
  onResultAction: (BulkResultAction) -> Unit = {},
  onReplayOnboarding: () -> Unit = {},
  showCheckForUpdates: Boolean = false,
  onCheckForUpdates: () -> Unit = {},
) {
  var open by remember { mutableStateOf(initiallyOpen) }
  var showDiagnostics by remember { mutableStateOf(false) }
  var showResultActionDialog by remember { mutableStateOf(false) }
  var showRelatedApps by remember { mutableStateOf(false) }
  if (showDiagnostics) {
    DiagnosticsDialog(
      onDismissRequest = { showDiagnostics = false },
      title = stringResource(R.string.diagnostics_and_logs),
      closeLabel = stringResource(R.string.close),
    )
  }
  if (showRelatedApps) {
    RelatedAppsDialog(
      showReleaseDeck = showCheckForUpdates,
      onDismiss = { showRelatedApps = false },
    )
  }
  if (showResultActionDialog) {
    ResultActionDialog(
      current = resultAction,
      onSelect = {
        onResultAction(it)
        showResultActionDialog = false
      },
      onDismiss = { showResultActionDialog = false },
    )
  }
  val label = stringResource(R.string.settings_and_privacy)
  Box(modifier) {
    IconTooltip(label) {
      EnergyIconButton(onClick = { open = true }) {
        Icon(painterResource(R.drawable.ic_settings), contentDescription = label)
      }
    }
    BorealisDropdownMenu(
      expanded = open,
      onDismissRequest = { open = false },
    ) {
      EnergyThemeSwitchRow(
        mode = themeMode,
        onModeChange = onThemeMode,
        title = stringResource(R.string.settings_appearance),
        lightLabel = stringResource(R.string.theme_light),
        darkLabel = stringResource(R.string.theme_dark),
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
      )
      MenuItem(R.string.rerun_setup_guide) {
        open = false
        onReplayOnboarding()
      }
      MenuItem(R.string.diagnostics_and_logs) {
        open = false
        showDiagnostics = true
      }
      if (showCheckForUpdates) {
        MenuItem(R.string.check_for_updates) {
          open = false
          onCheckForUpdates()
        }
      }
      EnergyDivider(modifier = Modifier.padding(vertical = 4.dp))
      MenuItem(R.string.open_found_videos) {
        open = false
        showResultActionDialog = true
      }
      EnergyDivider(modifier = Modifier.padding(vertical = 4.dp))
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
      EnergyDivider(modifier = Modifier.padding(vertical = 4.dp))
      MenuItem(R.string.works_well_with) {
        open = false
        showRelatedApps = true
      }
    }
  }
}

@Composable
private fun MenuItem(@StringRes label: Int, onClick: () -> Unit) {
  DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = onClick)
}

@Composable
private fun ResultActionDialog(
  current: BulkResultAction,
  onSelect: (BulkResultAction) -> Unit,
  onDismiss: () -> Unit,
) {
  EnergyDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties = DialogProperties(usePlatformDefaultWidth = false),
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.open_found_videos)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BulkResultAction.entries.forEach { action ->
          val labelRes =
            when (action) {
              BulkResultAction.IN_APP_PLAYER -> R.string.result_action_in_app
              BulkResultAction.OPEN_YOUTUBE -> R.string.result_action_youtube
              BulkResultAction.QUEUE_REVIEW -> R.string.result_action_review
            }
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .selectable(
                  selected = action == current,
                  role = Role.RadioButton,
                  onClick = { onSelect(action) },
                )
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            EnergyRadio(selected = action == current, onClick = null)
            Text(stringResource(labelRes), style = MaterialTheme.typography.bodyLarge)
          }
        }
      }
    },
    confirmButton = {
      EnergyButton(onClick = onDismiss) {
        Text(stringResource(R.string.close))
      }
    },
  )
}

@Composable
private fun RelatedAppsDialog(
  showReleaseDeck: Boolean,
  onDismiss: () -> Unit,
) {
  EnergyDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties = DialogProperties(usePlatformDefaultWidth = false),
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.works_well_with)) },
    text = {
      RelatedAppsSection(
        apps =
          listOfNotNull(
            EcosystemApps.OpenPlayer,
            EcosystemApps.ReleaseDeck.takeIf { showReleaseDeck },
          ),
        title = "",
      )
    },
    confirmButton = {
      EnergyButton(onClick = onDismiss) {
        Text(stringResource(R.string.close))
      }
    },
  )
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
