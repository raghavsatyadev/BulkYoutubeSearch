package io.github.raghavsatyadev.bys.ui.onboarding

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingCustomScope
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFeature
import io.github.raghavsatyadev.appkit.onboarding.OnboardingIcons
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupItem
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSummaryHighlight
import io.github.raghavsatyadev.appkit.onboarding.OnboardingTextField
import io.github.raghavsatyadev.bys.R

const val STEP_FEATURES = "features"
const val STEP_SEPARATOR = "separator"
const val STEP_API_KEY = "api_key"
const val STEP_READY = "ready"

const val FIELD_KEY_NAME = "name"
const val FIELD_API_KEY = "key"

/** Live state shown inside the BYS first-run guide. */
@Immutable
data class BysOnboardingState(
  val keysCount: Int = 0,
  val separatorMode: BulkSeparatorMode = BulkSeparatorMode.SMART,
  val isKeySaved: (String) -> Boolean = { false },
  val savingKey: Boolean = false,
  val keyVerifyError: String? = null,
)

/** Actions invoked directly from the setup guide. */
data class BysOnboardingActions(
  val saveApiKey: (appName: String, apiKey: String) -> Unit = { _, _ -> },
  val onApiKeyInputChanged: () -> Unit = {},
  val openApiKeyConsole: () -> Unit = {},
)

internal fun validateApiKeyInput(res: Resources, raw: String): String? =
  if (raw.trim().any(Char::isWhitespace)) res.getString(R.string.onboarding_key_error_spaces)
  else null

/**
 * Pure step builder for Bulk YouTube Search:
 * 1. What the app does (read-only features)
 * 2. How lists are split (default separator choice + live example)
 * 3. YouTube API key (optional secret input + where to get a key)
 * 4. Ready summary
 */
internal fun buildBysOnboardingSteps(
  res: Resources,
  answers: OnboardingAnswers,
  state: BysOnboardingState,
  actions: BysOnboardingActions,
  separatorStepBody: @Composable OnboardingCustomScope.() -> Unit,
): List<OnboardingStep> =
  listOf(
    featuresStep(res),
    separatorStep(res, separatorStepBody),
    apiKeyStep(res, answers, state, actions),
    readyStep(res, answers, state),
  )

private fun featuresStep(res: Resources) =
  OnboardingStep.WalkthroughStep(
    id = STEP_FEATURES,
    eyebrow = res.getString(R.string.onboarding_features_eyebrow),
    title = res.getString(R.string.onboarding_features_title),
    subtitle = res.getString(R.string.onboarding_features_subtitle),
    features =
      listOf(
        OnboardingFeature(
          title = res.getString(R.string.onboarding_feature_list_title),
          description = res.getString(R.string.onboarding_feature_list_desc),
          icon = OnboardingIcons.Sparkle,
        ),
        OnboardingFeature(
          title = res.getString(R.string.onboarding_feature_search_title),
          description = res.getString(R.string.onboarding_feature_search_desc),
          icon = OnboardingIcons.Check,
        ),
        OnboardingFeature(
          title = res.getString(R.string.onboarding_feature_review_title),
          description = res.getString(R.string.onboarding_feature_review_desc),
          icon = OnboardingIcons.Play,
        ),
        OnboardingFeature(
          title = res.getString(R.string.onboarding_feature_export_title),
          description = res.getString(R.string.onboarding_feature_export_desc),
          icon = OnboardingIcons.Shield,
        ),
      ),
  )

private fun separatorStep(
  res: Resources,
  separatorStepBody: @Composable OnboardingCustomScope.() -> Unit,
) =
  OnboardingStep.CustomStep(
    id = STEP_SEPARATOR,
    eyebrow = res.getString(R.string.onboarding_separator_eyebrow),
    title = res.getString(R.string.onboarding_separator_title),
    subtitle = res.getString(R.string.onboarding_separator_subtitle),
    content = separatorStepBody,
  )

private fun apiKeyStep(
  res: Resources,
  answers: OnboardingAnswers,
  state: BysOnboardingState,
  actions: BysOnboardingActions,
): OnboardingStep.TextInputStep {
  val nameField =
    OnboardingTextField(
      id = FIELD_KEY_NAME,
      label = res.getString(R.string.onboarding_key_name_label),
      placeholder = res.getString(R.string.onboarding_key_name_placeholder),
      helperText = res.getString(R.string.onboarding_key_name_helper),
      required = false,
    )
  val rawKey =
    answers.secrets[OnboardingAnswers.fieldKey(STEP_API_KEY, FIELD_API_KEY)].orEmpty().trim()
  val keyError = if (rawKey.isNotEmpty()) validateApiKeyInput(res, rawKey) else null
  val keyField =
    OnboardingTextField(
      id = FIELD_API_KEY,
      label = res.getString(R.string.onboarding_key_value_label),
      placeholder = res.getString(R.string.onboarding_key_value_placeholder),
      helperText = keyError ?: res.getString(R.string.onboarding_key_value_helper),
      required = false,
      secret = true,
      validate = { validateApiKeyInput(res, it) },
    )

  val typedName = answers.fieldValue(STEP_API_KEY, nameField).trim()
  val typedKey = answers.fieldValue(STEP_API_KEY, keyField).trim()
  val typedKeySaved = typedKey.isNotEmpty() && state.isKeySaved(typedKey)

  val subtitle =
    if (state.keysCount > 0) {
      res.getQuantityString(
        R.plurals.onboarding_key_subtitle_present,
        state.keysCount,
        state.keysCount,
      )
    } else {
      res.getString(R.string.onboarding_key_subtitle_missing)
    }

  val check =
    when {
      typedKey.isNotEmpty() && keyError != null ->
        OnboardingSetupItem(
          id = "api_key_guide",
          title = res.getString(R.string.onboarding_key_guide_title),
          subtitle = res.getString(R.string.onboarding_key_guide_steps),
          actionLabel = res.getString(R.string.onboarding_key_open_console),
          status = OnboardingSetupStatus.NeedsAttention(keyError),
          icon = OnboardingIcons.Shield,
          onAction = actions.openApiKeyConsole,
        )
      typedKeySaved ->
        OnboardingSetupItem(
          id = "save_api_key",
          title = res.getString(R.string.onboarding_key_just_saved_title),
          subtitle = res.getString(R.string.onboarding_key_just_saved_subtitle),
          actionLabel = res.getString(R.string.onboarding_key_saved_badge),
          status = OnboardingSetupStatus.Completed,
          icon = OnboardingIcons.Check,
          onAction = actions.openApiKeyConsole,
        )
      typedKey.isNotEmpty() -> {
        val effectiveName = typedName.ifEmpty {
          res.getString(R.string.onboarding_key_default_name)
        }
        OnboardingSetupItem(
          id = "save_api_key",
          title = res.getString(R.string.onboarding_key_save_title),
          subtitle = res.getString(R.string.onboarding_key_save_subtitle),
          actionLabel =
            res.getString(
              if (state.savingKey) R.string.verifying_key else R.string.onboarding_key_save_action
            ),
          status =
            when {
              state.savingKey -> OnboardingSetupStatus.InProgress
              state.keyVerifyError != null ->
                OnboardingSetupStatus.NeedsAttention(state.keyVerifyError)
              else -> OnboardingSetupStatus.Pending
            },
          icon = OnboardingIcons.Shield,
          onAction = { if (!state.savingKey) actions.saveApiKey(effectiveName, typedKey) },
        )
      }
      state.keysCount > 0 ->
        OnboardingSetupItem(
          id = "api_key_guide",
          title = res.getString(R.string.onboarding_key_saved_title),
          subtitle =
            res.getQuantityString(
              R.plurals.onboarding_key_saved_subtitle,
              state.keysCount,
              state.keysCount,
            ),
          actionLabel = res.getString(R.string.onboarding_key_open_console),
          status = OnboardingSetupStatus.Completed,
          helperHint = res.getString(R.string.onboarding_key_guide_steps),
          icon = OnboardingIcons.Check,
          onAction = actions.openApiKeyConsole,
        )
      else ->
        OnboardingSetupItem(
          id = "api_key_guide",
          title = res.getString(R.string.onboarding_key_guide_title),
          subtitle = res.getString(R.string.onboarding_key_guide_steps),
          actionLabel = res.getString(R.string.onboarding_key_open_console),
          status = OnboardingSetupStatus.Pending,
          helperHint = res.getString(R.string.onboarding_key_guide_hint),
          icon = OnboardingIcons.Shield,
          onAction = actions.openApiKeyConsole,
        )
    }

  return OnboardingStep.TextInputStep(
    id = STEP_API_KEY,
    eyebrow = res.getString(R.string.onboarding_key_eyebrow),
    title = res.getString(R.string.onboarding_key_title),
    subtitle = subtitle,
    fields = listOf(nameField, keyField),
    check = check,
  )
}

private fun readyStep(
  res: Resources,
  answers: OnboardingAnswers,
  state: BysOnboardingState,
): OnboardingStep.ReadyStep {
  val chosenSeparator =
    answers.selectedOption(STEP_SEPARATOR)?.let(BulkSeparatorMode::fromId) ?: state.separatorMode
  val separatorValue =
    res.getString(
      when (chosenSeparator) {
        BulkSeparatorMode.SMART -> R.string.onboarding_separator_smart_title
        BulkSeparatorMode.NEWLINE_ONLY -> R.string.onboarding_separator_newline_title
        BulkSeparatorMode.COMMA_ONLY -> R.string.onboarding_separator_comma_title
      }
    )

  val effectiveKeysCount = state.keysCount
  val hasKeys = effectiveKeysCount > 0

  return OnboardingStep.ReadyStep(
    id = STEP_READY,
    eyebrow = res.getString(R.string.onboarding_ready_eyebrow),
    title =
      res.getString(
        if (hasKeys) R.string.onboarding_ready_title else R.string.onboarding_unfinished_title
      ),
    subtitle =
      res.getString(
        if (hasKeys) R.string.onboarding_ready_subtitle else R.string.onboarding_unfinished_subtitle
      ),
    summaryItems =
      listOf(
        OnboardingSummaryHighlight(
          label = res.getString(R.string.onboarding_summary_separator),
          value = separatorValue,
          icon = OnboardingIcons.Check,
        ),
        OnboardingSummaryHighlight(
          label = res.getString(R.string.onboarding_summary_keys),
          value =
            if (hasKeys) {
              res.getQuantityString(
                R.plurals.onboarding_summary_keys_saved,
                effectiveKeysCount,
                effectiveKeysCount,
              )
            } else {
              res.getString(R.string.onboarding_summary_keys_none)
            },
          icon = OnboardingIcons.Check.takeIf { hasKeys },
        ),
      ),
    primaryActionLabel = res.getString(R.string.onboarding_ready_cta),
  )
}
