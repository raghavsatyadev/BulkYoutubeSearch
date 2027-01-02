@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.onboarding

import android.content.res.Configuration
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.energy.EnergyThemeToggleButton
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowScaffold
import io.github.raghavsatyadev.appkit.onboarding.rememberOnboardingFlowState
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.AppViewModel
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.bys.ui.theme.ThemePrefs
import io.github.raghavsatyadev.bys.ui.theme.savedThemeMode
import io.github.raghavsatyadev.support.Constants.Other.YOUTUBE_API_CONSOLE_URL
import io.github.raghavsatyadev.support.extensions.ImplicitIntentExtensions.openBrowser

/** Stateful first-run setup guide wired to BYS preferences and API key storage. */
@Composable
fun BysOnboardingScreen(
  viewModel: AppViewModel,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val res = LocalResources.current
  val keys by viewModel.keys.collectAsStateWithLifecycle()
  val savingApiKey by viewModel.savingApiKey.collectAsStateWithLifecycle()
  val apiKeyError by viewModel.apiKeyError.collectAsStateWithLifecycle()
  val savedConfig = rememberOnboardingConfig()
  val themeMode = savedThemeMode()
  val savedKeys = keys.orEmpty()

  val state =
    BysOnboardingState(
      keysCount = savedKeys.size,
      separatorMode = savedConfig.separatorMode,
      isKeySaved = { candidate -> savedKeys.any { it.key == candidate } },
      savingKey = savingApiKey,
      keyVerifyError = apiKeyError,
    )
  val actions =
    BysOnboardingActions(
      saveApiKey = { name, key -> viewModel.addKey(name, key) },
      onApiKeyInputChanged = viewModel::clearApiKeyError,
      openApiKeyConsole = { context.openBrowser(YOUTUBE_API_CONSOLE_URL) },
    )
  var jumpToStepId by remember { mutableStateOf<String?>(null) }

  fun completeOnboarding(answers: OnboardingAnswers) {
    val separator =
      answers.selectedOption(STEP_SEPARATOR)?.let(BulkSeparatorMode::fromId)
        ?: savedConfig.separatorMode
    OnboardingPrefs.complete(
      context = context,
      separatorMode = separator,
      resultAction = savedConfig.resultAction,
    )
    onFinished()
  }

  fun finishWith(answers: OnboardingAnswers, saveEnteredKey: Boolean) {
    if (saveEnteredKey) {
      val enteredKey =
        answers.secrets[OnboardingAnswers.fieldKey(STEP_API_KEY, FIELD_API_KEY)].orEmpty().trim()
      if (
        enteredKey.isNotEmpty() &&
          apiKeyError == null &&
          validateApiKeyInput(res, enteredKey) == null &&
          savedKeys.none { it.key == enteredKey }
      ) {
        val enteredName =
          answers.texts[OnboardingAnswers.fieldKey(STEP_API_KEY, FIELD_KEY_NAME)].orEmpty().trim()
        val effectiveName = enteredName.ifEmpty {
          res.getString(R.string.onboarding_key_default_name)
        }
        viewModel.addKey(
          appName = effectiveName,
          key = enteredKey,
          onFailure = { jumpToStepId = STEP_API_KEY },
          onSuccess = { completeOnboarding(answers) },
        )
        return
      }
    }
    completeOnboarding(answers)
  }

  BysOnboardingScreenContent(
    state = state,
    actions = actions,
    initialAnswers =
      OnboardingAnswers(selections = mapOf(STEP_SEPARATOR to setOf(savedConfig.separatorMode.id))),
    themeMode = themeMode,
    onThemeMode = { ThemePrefs.set(context, it) },
    onComplete = { answers -> finishWith(answers, saveEnteredKey = true) },
    onSkip = { answers -> finishWith(answers, saveEnteredKey = false) },
    requestedStepId = jumpToStepId,
    onStepJumpHandled = { jumpToStepId = null },
    modifier = modifier,
  )
}

/** Stateless first-run setup guide driven by AppKit's [OnboardingFlowScaffold]. */
@Composable
fun BysOnboardingScreenContent(
  state: BysOnboardingState,
  actions: BysOnboardingActions,
  onComplete: (OnboardingAnswers) -> Unit,
  onSkip: (OnboardingAnswers) -> Unit,
  modifier: Modifier = Modifier,
  initialAnswers: OnboardingAnswers =
    OnboardingAnswers(selections = mapOf(STEP_SEPARATOR to setOf(state.separatorMode.id))),
  themeMode: AppThemeMode = AppThemeMode.DARK,
  onThemeMode: (AppThemeMode) -> Unit = {},
  initialStepId: String? = null,
  requestedStepId: String? = null,
  onStepJumpHandled: () -> Unit = {},
) {
  val res = LocalResources.current
  val flowState =
    rememberOnboardingFlowState(initialAnswers = initialAnswers, onComplete = onComplete) { answers
      ->
      buildBysOnboardingSteps(
        res = res,
        answers = answers,
        state = state,
        actions = actions,
        separatorStepBody = {
          val selected =
            this.answers.selectedOption(STEP_SEPARATOR)?.let(BulkSeparatorMode::fromId)
              ?: state.separatorMode
          BulkSeparatorStepContent(
            selectedMode = selected,
            onSelectMode = { mode -> updateAnswers { it.withOption(STEP_SEPARATOR, mode.id) } },
          )
        },
      )
    }

  val currentKeyInput =
    flowState.answers.secrets[OnboardingAnswers.fieldKey(STEP_API_KEY, FIELD_API_KEY)].orEmpty()
  var previousKeyInput by remember { mutableStateOf(currentKeyInput) }
  LaunchedEffect(currentKeyInput) {
    if (currentKeyInput != previousKeyInput) {
      previousKeyInput = currentKeyInput
      actions.onApiKeyInputChanged()
    }
  }

  if (initialStepId != null) {
    remember(flowState, initialStepId) { flowState.jumpTo(initialStepId) }
  }
  LaunchedEffect(requestedStepId) {
    if (requestedStepId != null) {
      flowState.jumpTo(requestedStepId)
      onStepJumpHandled()
    }
  }

  OnboardingFlowScaffold(
    state = flowState,
    onSkip = { onSkip(flowState.answers) },
    topBarTrailing = {
      EnergyThemeToggleButton(
        mode = themeMode,
        onModeChange = onThemeMode,
        toLightLabel = stringResource(R.string.theme_switch_to_light),
        toDarkLabel = stringResource(R.string.theme_switch_to_dark),
      )
    },
    modifier = modifier,
  )
}

@Preview(name = "Onboarding - Features Light", showBackground = true)
@Composable
private fun PreviewBysOnboardingLight() {
  AppTheme(darkTheme = false) {
    BysOnboardingScreenContent(
      state = BysOnboardingState(),
      actions = BysOnboardingActions(),
      onComplete = {},
      onSkip = {},
      themeMode = AppThemeMode.LIGHT,
    )
  }
}

@Preview(
  name = "Onboarding - API Key Dark",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewBysOnboardingApiKeyDark() {
  AppTheme(darkTheme = true) {
    BysOnboardingScreenContent(
      state = BysOnboardingState(keysCount = 0),
      actions = BysOnboardingActions(),
      onComplete = {},
      onSkip = {},
      themeMode = AppThemeMode.DARK,
      initialStepId = STEP_API_KEY,
    )
  }
}
