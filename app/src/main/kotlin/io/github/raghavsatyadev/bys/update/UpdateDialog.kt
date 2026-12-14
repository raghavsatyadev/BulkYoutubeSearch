@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.update

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import java.io.File

/** Shows the update dialog and hands a finished download to the system installer. */
@Composable
fun SelfUpdateHost(viewModel: UpdateViewModel) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val installSettings =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      val current = viewModel.state.value
      if (current is UpdateState.Downloaded && GitHubUpdater.canInstall(context)) {
        launchInstaller(context, current.apk)
      }
    }
  val install: (File) -> Unit = { apk ->
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !GitHubUpdater.canInstall(context)) {
      installSettings.launch(GitHubUpdater.installSettingsIntent(context))
    } else {
      launchInstaller(context, apk)
    }
  }

  LaunchedEffect(state) {
    val current = state
    if (current is UpdateState.Downloaded && current.launchInstaller) {
      viewModel.onInstallerLaunched()
      install(current.apk)
    }
  }

  UpdateDialog(
    state = state,
    canInstall = state !is UpdateState.Downloaded || GitHubUpdater.canInstall(context),
    onDownload = viewModel::download,
    onInstall = install,
    onDismiss = viewModel::dismiss,
  )
}

private fun launchInstaller(context: Context, apk: File) {
  context.startActivity(GitHubUpdater.installIntent(context, apk))
}

@Composable
fun UpdateDialog(
  state: UpdateState,
  canInstall: Boolean,
  onDownload: (AppUpdate) -> Unit,
  onInstall: (File) -> Unit,
  onDismiss: () -> Unit,
) {
  if (state == UpdateState.Hidden) return
  val update =
    when (state) {
      is UpdateState.Available -> state.update
      is UpdateState.Downloading -> state.update
      is UpdateState.DownloadFailed -> state.update
      is UpdateState.Downloaded -> state.update
      else -> null
    }

  AlertDialog(
    // A tap outside must not throw away a running download.
    onDismissRequest = { if (state !is UpdateState.Downloading) onDismiss() },
    title = {
      Text(
        if (update != null) stringResource(R.string.update_available_title, update.version)
        else stringResource(R.string.update_title)
      )
    },
    text = { UpdateMessage(state, canInstall) },
    confirmButton = {
      when (state) {
        is UpdateState.Available ->
          DialogButton(R.string.update_download) { onDownload(state.update) }
        is UpdateState.DownloadFailed ->
          DialogButton(R.string.update_retry) { onDownload(state.update) }
        is UpdateState.Downloaded -> DialogButton(R.string.update_install) { onInstall(state.apk) }
        else -> Unit
      }
    },
    dismissButton = {
      val label =
        when (state) {
          is UpdateState.Available,
          is UpdateState.Downloaded -> R.string.update_later
          UpdateState.UpToDate,
          UpdateState.CheckFailed -> R.string.update_close
          else -> R.string.update_cancel
        }
      DialogButton(label, onDismiss)
    },
  )
}

@Composable
private fun UpdateMessage(state: UpdateState, canInstall: Boolean) {
  Column(
    modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    when (state) {
      UpdateState.Hidden -> Unit
      UpdateState.Checking -> Text(stringResource(R.string.update_checking))
      UpdateState.UpToDate -> Text(stringResource(R.string.update_up_to_date))
      UpdateState.CheckFailed -> Text(stringResource(R.string.update_check_failed))
      is UpdateState.Available -> {
        Text(stringResource(R.string.update_available_message))
        if (state.update.notes.isNotEmpty()) {
          Text(state.update.notes, style = MaterialTheme.typography.bodySmall)
        }
      }
      is UpdateState.Downloading -> {
        Text(stringResource(R.string.update_downloading))
        LinearWavyProgressIndicator(
          progress = { state.progress },
          modifier = Modifier.fillMaxWidth(),
        )
      }
      is UpdateState.DownloadFailed -> Text(stringResource(R.string.update_download_failed))
      is UpdateState.Downloaded ->
        Text(
          stringResource(if (canInstall) R.string.update_ready else R.string.update_allow_installs)
        )
    }
  }
}

@Composable
private fun DialogButton(@StringRes label: Int, onClick: () -> Unit) {
  TextButton(onClick = onClick) { Text(stringResource(label)) }
}

@Composable
private fun UpdateDialogPreviewHost(state: UpdateState, darkTheme: Boolean) {
  AppTheme(darkTheme = darkTheme) {
    UpdateDialog(
      state = state,
      canInstall = true,
      onDownload = {},
      onInstall = {},
      onDismiss = {},
    )
  }
}

private val previewUpdate =
  AppUpdate(version = "0.0.5", notes = "Faster bulk search and a few fixes.", url = "", size = 0L)

@Preview(name = "Light - available")
@Composable
private fun UpdateDialogAvailablePreview() {
  UpdateDialogPreviewHost(UpdateState.Available(previewUpdate), darkTheme = false)
}

@Preview(name = "Dark - downloading", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun UpdateDialogDownloadingPreview() {
  UpdateDialogPreviewHost(UpdateState.Downloading(previewUpdate, 0.4f), darkTheme = true)
}
