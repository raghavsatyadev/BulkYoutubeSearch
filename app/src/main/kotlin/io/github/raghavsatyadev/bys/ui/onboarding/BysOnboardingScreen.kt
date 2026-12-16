@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.onboarding

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowScaffold
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowState
import io.github.raghavsatyadev.appkit.onboarding.rememberOnboardingFlowState
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveThemeToggleButton
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.AppViewModel
import io.github.raghavsatyadev.bys.ui.review.ReviewViewModel
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.bys.ui.theme.ThemePrefs
import io.github.raghavsatyadev.bys.ui.theme.savedThemeMode
import io.github.raghavsatyadev.support.JsonFilePicker
import io.github.raghavsatyadev.support.getFileNameFromUri

/** Stateful adaptive onboarding journey wired to BYS ViewModels and preferences. */
@Composable
fun BysOnboardingScreen(
  viewModel: AppViewModel,
  reviewViewModel: ReviewViewModel,
  onFinished: () -> Unit,
) {
  val context = LocalContext.current
  @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
  val keys by viewModel.keys.collectAsStateWithLifecycle()
  val selectedFile by viewModel.selectedFile.collectAsStateWithLifecycle()
  val reviewFolderUri by reviewViewModel.folderUri.collectAsStateWithLifecycle()
  val savedConfig = rememberOnboardingConfig()
  val themeMode = savedThemeMode()

  var showAddKeyDialog by remember { mutableStateOf(false) }
  var invalidJsonDialog by remember { mutableStateOf(false) }
  var starterQueries by remember { mutableStateOf<List<String>>(emptyList()) }
  var separatorOverride by remember { mutableStateOf(savedConfig.separatorMode) }
  var actionOverride by remember { mutableStateOf(savedConfig.resultAction) }

  val jsonPicker =
    rememberLauncherForActivityResult(JsonFilePicker()) { uri ->
      if (uri != null) {
        viewModel.onJsonPicked(uri, uri.getFileNameFromUri(context), context.contentResolver) {
          invalidJsonDialog = true
        }
      }
    }

  val folderPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
      if (uri != null) reviewViewModel.onFolderPicked(uri)
    }

  val clipboardText = clipboard.getText()?.text.orEmpty()
  val setupState =
    BysSetupState(
      keysCount = keys?.size ?: 0,
      selectedJsonFile = selectedFile,
      reviewFolderSelected = !reviewFolderUri.isNullOrBlank(),
      starterBatchCount = starterQueries.size,
      hasClipboardText = clipboardText.isNotBlank(),
      separatorMode = separatorOverride,
      resultAction = actionOverride,
    )

  fun finishWith(answers: OnboardingAnswers) {
    val goal = BulkOnboardingGoal.fromId(answers.selectedOption(STEP_GOAL))
    val sep =
      answers.selectedOption(STEP_SEPARATOR)?.let { BulkSeparatorMode.fromId(it) }
        ?: separatorOverride
    val action =
      answers.selectedOption(STEP_RESULT_ACTION)?.let { BulkResultAction.fromId(it) }
        ?: actionOverride
    OnboardingPrefs.complete(
      context = context,
      goal = goal,
      separatorMode = sep,
      resultAction = action,
      starterQueries = starterQueries,
    )
    onFinished()
  }

  val flowState =
    rememberOnboardingFlowState(
      initialAnswers =
        OnboardingAnswers(
          selections =
            mapOf(
              STEP_GOAL to setOf(savedConfig.goal.id),
              STEP_SEPARATOR to setOf(savedConfig.separatorMode.id),
              STEP_RESULT_ACTION to setOf(savedConfig.resultAction.id),
            )
        ),
      onComplete = ::finishWith,
    ) { answers ->
      buildBysOnboardingSteps(
        answers = answers,
        setupState = setupState,
        callbacks =
          BysSetupCallbacks(
            onAddApiKey = { showAddKeyDialog = true },
            onLoadStarterBatch = { starterQueries = STARTER_SAMPLE_QUERIES },
            onPasteClipboard = {
              val parsed = separatorOverride.parse(clipboard.getText()?.text.orEmpty())
              starterQueries = parsed.ifEmpty { STARTER_SAMPLE_QUERIES }
            },
            onPickJsonFile = { jsonPicker.launch(Unit) },
            onPickReviewFolder = { folderPicker.launch(null) },
            onCycleSeparator = { separatorOverride = separatorOverride.next() },
            onCycleResultAction = { actionOverride = actionOverride.next() },
          ),
      )
    }

  BysOnboardingScreenContent(
    state = flowState,
    onSkip = { finishWith(flowState.answers) },
    themeMode = themeMode,
    onThemeMode = { ThemePrefs.set(context, it) },
    showAddKeyDialog = showAddKeyDialog,
    onDismissAddKeyDialog = { showAddKeyDialog = false },
    onAddKey = { name, key ->
      viewModel.addKey(name, key)
      showAddKeyDialog = false
    },
    showInvalidJsonDialog = invalidJsonDialog,
    onDismissInvalidJsonDialog = { invalidJsonDialog = false },
  )
}

/** Stateless onboarding screen host for previews and clean separation. */
@Composable
fun BysOnboardingScreenContent(
  state: OnboardingFlowState,
  onSkip: () -> Unit,
  themeMode: AppThemeMode = AppThemeMode.DARK,
  onThemeMode: (AppThemeMode) -> Unit = {},
  showAddKeyDialog: Boolean = false,
  onDismissAddKeyDialog: () -> Unit = {},
  onAddKey: (appName: String, apiKey: String) -> Unit = { _, _ -> },
  showInvalidJsonDialog: Boolean = false,
  onDismissInvalidJsonDialog: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  OnboardingFlowScaffold(
    state = state,
    onSkip = onSkip,
    topBarTrailing = {
      ExpressiveThemeToggleButton(
        mode = themeMode,
        onModeChange = onThemeMode,
        toLightLabel = stringResource(R.string.theme_switch_to_light),
        toDarkLabel = stringResource(R.string.theme_switch_to_dark),
      )
    },
    modifier = modifier,
  )

  if (showAddKeyDialog) {
    OnboardingAddKeyDialog(onDismiss = onDismissAddKeyDialog, onAdd = onAddKey)
  }

  if (showInvalidJsonDialog) {
    AlertDialog(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).widthIn(max = 520.dp),
      properties = DialogProperties(usePlatformDefaultWidth = false),
      onDismissRequest = onDismissInvalidJsonDialog,
      title = { Text(stringResource(R.string.invalid_file_title)) },
      text = {
        Text(stringResource(io.github.raghavsatyadev.support.R.string.warning_invalid_json_file))
      },
      confirmButton = {
        TextButton(onClick = onDismissInvalidJsonDialog, shapes = ButtonDefaults.shapes()) {
          Text(stringResource(android.R.string.ok))
        }
      },
    )
  }
}

@Composable
private fun OnboardingAddKeyDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
  var name by remember { mutableStateOf("") }
  var key by remember { mutableStateOf("") }
  var tried by remember { mutableStateOf(false) }

  AlertDialog(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).widthIn(max = 520.dp),
    properties = DialogProperties(usePlatformDefaultWidth = false),
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.add_api_key)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.key_app_name)) },
          isError = tried && name.isBlank(),
          singleLine = true,
        )
        OutlinedTextField(
          value = key,
          onValueChange = { key = it },
          label = { Text(stringResource(R.string.api_key_hint)) },
          isError = tried && key.isBlank(),
          singleLine = true,
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          tried = true
          if (name.isNotBlank() && key.isNotBlank()) onAdd(name.trim(), key.trim())
        },
        shapes = ButtonDefaults.shapes(),
      ) {
        Text(stringResource(R.string.add_key))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
        Text(stringResource(android.R.string.cancel))
      }
    },
  )
}

@Preview(name = "Onboarding - Step 1 Light", showBackground = true)
@Composable
private fun PreviewBysOnboardingStep1Light() {
  AppTheme(darkTheme = false) {
    val state =
      rememberOnboardingFlowState(
        initialAnswers =
          OnboardingAnswers(
            selections = mapOf(STEP_GOAL to setOf(BulkOnboardingGoal.PASTE_SONGS.id))
          ),
        onComplete = {},
      ) { answers ->
        buildBysOnboardingSteps(
          answers = answers,
          setupState = BysSetupState(keysCount = 1),
          callbacks = BysSetupCallbacks(),
        )
      }
    BysOnboardingScreenContent(state = state, onSkip = {}, themeMode = AppThemeMode.LIGHT)
  }
}

@Preview(
  name = "Onboarding - Setup Dark",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewBysOnboardingSetupDark() {
  AppTheme(darkTheme = true) {
    val state =
      rememberOnboardingFlowState(
        initialAnswers =
          OnboardingAnswers(
            selections = mapOf(STEP_GOAL to setOf(BulkOnboardingGoal.PASTE_SONGS.id))
          ),
        onComplete = {},
      ) { answers ->
        buildBysOnboardingSteps(
          answers = answers,
          setupState = BysSetupState(keysCount = 1, starterBatchCount = 3),
          callbacks = BysSetupCallbacks(),
        )
      }
    remember(state) { state.jumpTo(STEP_SETUP) }
    BysOnboardingScreenContent(state = state, onSkip = {}, themeMode = AppThemeMode.DARK)
  }
}
