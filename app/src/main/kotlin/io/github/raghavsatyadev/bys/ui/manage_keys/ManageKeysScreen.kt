@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.manage_keys

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.EnergySnackbarHost
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.AppViewModel
import io.github.raghavsatyadev.bys.ui.components.AdBanner
import io.github.raghavsatyadev.bys.ui.components.AppTopBar
import io.github.raghavsatyadev.bys.ui.components.EmptyState
import io.github.raghavsatyadev.bys.ui.components.ShapeIcon
import io.github.raghavsatyadev.bys.ui.found_songs.DelayedLoading
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.support.extensions.DateExtensions.formatMillisToDate
import io.github.raghavsatyadev.support.extensions.ImplicitIntentExtensions.copyToClipboard
import io.github.raghavsatyadev.support.models.general.APIKeyDetail
import io.github.raghavsatyadev.support.preferences.AppPrefsUtil
import kotlinx.coroutines.launch

@Composable
fun ManageKeysScreen(viewModel: AppViewModel, onBack: () -> Unit) {
  val keys by viewModel.keys.collectAsStateWithLifecycle()
  val pendingApiKey = viewModel.pendingApiKey
  val deleting by viewModel.deletingApiKey.collectAsStateWithLifecycle()
  val savingApiKey by viewModel.savingApiKey.collectAsStateWithLifecycle()
  val apiKeyError by viewModel.apiKeyError.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val snackbar = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  var adding by rememberSaveable { mutableStateOf(false) }
  var addName by rememberSaveable { mutableStateOf("") }
  val copied = stringResource(R.string.key_copied)

  ManageKeysScreenContent(
    keys = keys,
    onBack = onBack,
    onCopyKey = { key ->
      haptic.performHapticFeedback(HapticFeedbackType.Confirm)
      context.copyToClipboard(context.getString(R.string.api_key_hint), key.key)
      scope.launch { snackbar.showSnackbar(copied) }
    },
    onOpenAddDialog = { adding = true },
    onDismissAddDialog = {
      if (!savingApiKey) {
        adding = false
        addName = ""
        viewModel.updatePendingApiKey("")
        viewModel.clearApiKeyError()
      }
    },
    onAddKey = { name, key ->
      viewModel.addKey(name, key) {
        adding = false
        addName = ""
        viewModel.updatePendingApiKey("")
      }
    },
    onRequestDeleteKey = viewModel::setDeletingApiKey,
    onDismissDeleteDialog = { viewModel.setDeletingApiKey(null) },
    onConfirmDeleteKey = { key ->
      haptic.performHapticFeedback(HapticFeedbackType.Reject)
      viewModel.deleteKey(key.key)
      viewModel.setDeletingApiKey(null)
    },
    showAddDialog = adding,
    addKeyName = addName,
    onAddKeyNameChange = { addName = it },
    addKeyValue = pendingApiKey,
    onAddKeyValueChange = viewModel::updatePendingApiKey,
    savingApiKey = savingApiKey,
    apiKeyError = apiKeyError,
    keyPendingDelete = deleting,
    snackbarHostState = snackbar,
  )
}

@Composable
fun ManageKeysScreenContent(
  keys: List<APIKeyDetail>?,
  onBack: () -> Unit,
  onCopyKey: (APIKeyDetail) -> Unit,
  onOpenAddDialog: () -> Unit,
  onDismissAddDialog: () -> Unit,
  onAddKey: (appName: String, apiKey: String) -> Unit,
  onRequestDeleteKey: (APIKeyDetail) -> Unit,
  onDismissDeleteDialog: () -> Unit,
  onConfirmDeleteKey: (APIKeyDetail) -> Unit,
  modifier: Modifier = Modifier,
  showAddDialog: Boolean = false,
  addKeyName: String = "",
  onAddKeyNameChange: (String) -> Unit = {},
  addKeyValue: String = "",
  onAddKeyValueChange: (String) -> Unit = {},
  savingApiKey: Boolean = false,
  apiKeyError: String? = null,
  keyPendingDelete: APIKeyDetail? = null,
  snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
  nowMillis: Long = System.currentTimeMillis(),
) {
  val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  val layoutDirection = LocalLayoutDirection.current
  val uniqueKeys = remember(keys) { keys?.distinctBy { it.key } }

  EnergyScaffold(
    modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    topBar = {
      AppTopBar(
        title = stringResource(R.string.manage_keys),
        subtitle = uniqueKeys?.let { pluralStringResource(R.plurals.keys_count, it.size, it.size) },
        scrollBehavior = scroll,
        onBack = onBack,
      )
    },
    snackbarHost = { EnergySnackbarHost(snackbarHostState) },
    bottomBar = { AdBanner() },
  ) { padding ->
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      StageLight(hue = { EnergyHue.Gold }, gain = { 0.30f })
      when {
        uniqueKeys == null -> DelayedLoading(Modifier.fillMaxSize().padding(padding))
        uniqueKeys.isEmpty() ->
          EmptyState(
            painter = painterResource(R.drawable.ic_key),
            title = stringResource(R.string.no_keys_title),
            hint = stringResource(R.string.no_keys_hint),
            hue = EnergyHue.Gold,
            modifier =
              Modifier.widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                // Clear of the Add button.
                .padding(bottom = 64.dp),
          )
        else ->
          LazyColumn(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
            contentPadding =
              PaddingValues(
                start = padding.calculateStartPadding(layoutDirection) + 16.dp,
                end = padding.calculateEndPadding(layoutDirection) + 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 96.dp,
              ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            itemsIndexed(uniqueKeys, key = { _, key -> key.key }) { _, key ->
              KeyCard(
                key = key,
                nowMillis = nowMillis,
                modifier =
                  Modifier.animateItem(
                    fadeInSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                  ),
                onCopy = { onCopyKey(key) },
                onDelete = { onRequestDeleteKey(key) },
              )
            }
          }
      }
      val addLabel = stringResource(R.string.add_api_key)
      EnergyButton(
        onClick = onOpenAddDialog,
        hue = EnergyHue.Gold,
        modifier =
          Modifier.align(Alignment.BottomEnd).padding(padding).padding(16.dp).semantics {
            contentDescription = addLabel
          },
      ) {
        Icon(
          painterResource(R.drawable.ic_add),
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          stringResource(R.string.add_key),
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.clearAndSetSemantics {},
        )
      }
    }
  }

  if (showAddDialog) {
    AddKeyDialog(
      name = addKeyName,
      onNameChange = onAddKeyNameChange,
      key = addKeyValue,
      onKeyChange = onAddKeyValueChange,
      verifying = savingApiKey,
      verifyError = apiKeyError,
      onDismiss = onDismissAddDialog,
      onAdd = onAddKey,
    )
  }
  keyPendingDelete?.let { key ->
    EnergyDialog(
      modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
      properties = DialogProperties(usePlatformDefaultWidth = false),
      onDismissRequest = onDismissDeleteDialog,
      hue = EnergyHue.Coral,
      title = { Text(stringResource(R.string.confirm_delete_key_title)) },
      text = { Text(stringResource(R.string.confirm_delete_key_message)) },
      confirmButton = {
        EnergyButton(onClick = { onConfirmDeleteKey(key) }, hue = EnergyHue.Coral) {
          Text(stringResource(R.string.delete_key))
        }
      },
      dismissButton = {
        EnergyGhostButton(onClick = onDismissDeleteDialog) {
          Text(stringResource(android.R.string.cancel))
        }
      },
    )
  }
}

@Preview(name = "Light - Populated", showBackground = true)
@Composable
private fun PreviewManageKeysScreenPopulatedLight() {
  ManageKeysPreview(keys = previewSampleKeys)
}

@Preview(
  name = "Dark - Populated",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewManageKeysScreenPopulatedDark() {
  ManageKeysPreview(keys = previewSampleKeys)
}

@Preview(name = "Empty", showBackground = true)
@Composable
private fun PreviewManageKeysScreenEmpty() {
  ManageKeysPreview(keys = emptyList())
}

@Preview(name = "Add Key Dialog", showBackground = true)
@Composable
private fun PreviewManageKeysScreenAddDialog() {
  ManageKeysPreview(keys = previewSampleKeys, showAddDialog = true)
}

@Composable
private fun ManageKeysPreview(keys: List<APIKeyDetail>, showAddDialog: Boolean = false) {
  AppTheme {
    ManageKeysScreenContent(
      keys = keys,
      onBack = {},
      onCopyKey = {},
      onOpenAddDialog = {},
      onDismissAddDialog = {},
      onAddKey = { _, _ -> },
      onRequestDeleteKey = {},
      onDismissDeleteDialog = {},
      onConfirmDeleteKey = {},
      showAddDialog = showAddDialog,
      nowMillis = PREVIEW_NOW_MILLIS,
    )
  }
}

private const val PREVIEW_NOW_MILLIS = 1_730_000_000_000L

private val previewSampleKeys =
  listOf(
    APIKeyDetail(appName = "Personal YouTube Project", key = "example-youtube-key-1", expiry = 0L),
    APIKeyDetail(
      appName = "Backup Quota Key",
      key = "example-youtube-key-2",
      expiry = PREVIEW_NOW_MILLIS - 3_600_000L,
    ),
    APIKeyDetail(appName = "Home Server Key", key = "example-youtube-key-3", expiry = 0L),
  )

@Composable
private fun KeyCard(
  key: APIKeyDetail,
  nowMillis: Long,
  modifier: Modifier,
  onCopy: () -> Unit,
  onDelete: () -> Unit,
) {
  // YouTube daily quota resets at midnight Pacific time (America/Los_Angeles).
  val resetAt = AppPrefsUtil.nextQuotaResetMillis(key.expiry)
  val expired = AppPrefsUtil.isKeyQuotaExhausted(key.expiry, nowMillis)
  val dark = isDarkEnergy
  val stateHue = if (expired) EnergyHue.Coral else EnergyHue.Emerald
  GlassPanel(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    hue = if (expired) EnergyHue.Coral else null,
    glow = { if (expired) 0.42f else 0f },
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      ShapeIcon(
        painter = painterResource(R.drawable.ic_key),
        container = stateHue.core.copy(alpha = if (dark) 0.18f else 0.12f),
        content = if (dark) stateHue.darkInk else stateHue.ink,
        shape = MaterialShapes.Gem,
        size = 46.dp,
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          key.appName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          if (expired)
            stringResource(
              R.string.key_exhausted_on,
              resetAt.formatMillisToDate("dd MMM, HH:mm"),
            )
          else stringResource(R.string.key_ready),
          style = MaterialTheme.typography.bodySmall,
          color =
            if (expired) (if (dark) EnergyHue.Coral.darkInk else EnergyHue.Coral.ink)
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EnergyIconButton(onClick = onCopy) {
          Icon(
            painterResource(R.drawable.ic_copy),
            contentDescription = stringResource(R.string.copy_key_for, key.appName),
            modifier = Modifier.size(18.dp),
          )
        }
        EnergyIconButton(onClick = onDelete, hue = EnergyHue.Coral) {
          Icon(
            painterResource(R.drawable.ic_delete),
            contentDescription = stringResource(R.string.delete_key_for, key.appName),
            tint = if (dark) EnergyHue.Coral.darkInk else EnergyHue.Coral.ink,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun AddKeyDialog(
  name: String,
  onNameChange: (String) -> Unit,
  key: String,
  onKeyChange: (String) -> Unit,
  verifying: Boolean,
  verifyError: String?,
  onDismiss: () -> Unit,
  onAdd: (String, String) -> Unit,
) {
  var tried by rememberSaveable { mutableStateOf(false) }
  val nameError = tried && name.isBlank()
  val keyBlankError = tried && key.isBlank()
  val keyErrorMsg =
    when {
      keyBlankError -> stringResource(R.string.field_required)
      verifyError != null -> verifyError
      else -> null
    }
  EnergyDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties = DialogProperties(usePlatformDefaultWidth = false),
    onDismissRequest = { if (!verifying) onDismiss() },
    hue = EnergyHue.Gold,
    title = { Text(stringResource(R.string.add_api_key)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EnergyTextField(
          value = name,
          onValueChange = onNameChange,
          modifier = Modifier.fillMaxWidth(),
          label = stringResource(R.string.key_app_name),
          enabled = !verifying,
          isError = nameError,
          supportingText = if (nameError) stringResource(R.string.field_required) else null,
          singleLine = true,
          hue = EnergyHue.Gold,
        )
        EnergyTextField(
          value = key,
          onValueChange = onKeyChange,
          modifier = Modifier.fillMaxWidth(),
          label = stringResource(R.string.api_key_hint),
          enabled = !verifying,
          isError = keyErrorMsg != null,
          supportingText = keyErrorMsg,
          singleLine = true,
          hue = EnergyHue.Gold,
        )
      }
    },
    confirmButton = {
      EnergyButton(
        onClick = {
          tried = true
          if (name.isNotBlank() && key.isNotBlank()) onAdd(name.trim(), key.trim())
        },
        enabled = !verifying,
        hue = EnergyHue.Gold,
      ) {
        Text(stringResource(if (verifying) R.string.verifying_key else R.string.add_key))
      }
    },
    dismissButton = {
      EnergyGhostButton(onClick = onDismiss, enabled = !verifying) {
        Text(stringResource(android.R.string.cancel))
      }
    },
  )
}
