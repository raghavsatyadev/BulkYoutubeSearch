@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.onboarding

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.onboarding.OnboardingChoiceStepBody
import io.github.raghavsatyadev.appkit.onboarding.OnboardingIcons
import io.github.raghavsatyadev.appkit.onboarding.OnboardingOption
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.theme.AppTheme

/** Selector for the default list separator alongside a live example of how text is split. */
@Composable
internal fun BulkSeparatorStepContent(
  selectedMode: BulkSeparatorMode,
  onSelectMode: (BulkSeparatorMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val choiceStep =
    OnboardingStep.ChoiceStep(
      id = STEP_SEPARATOR,
      title = "",
      subtitle = "",
      options =
        listOf(
          OnboardingOption(
            id = BulkSeparatorMode.SMART.id,
            title = stringResource(R.string.onboarding_separator_smart_title),
            subtitle = stringResource(R.string.onboarding_separator_smart_desc),
            icon = OnboardingIcons.Sparkle,
          ),
          OnboardingOption(
            id = BulkSeparatorMode.NEWLINE_ONLY.id,
            title = stringResource(R.string.onboarding_separator_newline_title),
            subtitle = stringResource(R.string.onboarding_separator_newline_desc),
            icon = OnboardingIcons.Check,
          ),
          OnboardingOption(
            id = BulkSeparatorMode.COMMA_ONLY.id,
            title = stringResource(R.string.onboarding_separator_comma_title),
            subtitle = stringResource(R.string.onboarding_separator_comma_desc),
            icon = OnboardingIcons.Play,
          ),
        ),
    )

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    // Above the choices, so its change is visible while picking one on a small phone.
    BulkLivePreviewCard(separatorMode = selectedMode)
    OnboardingChoiceStepBody(
      step = choiceStep,
      selectedOptionIds = setOf(selectedMode.id),
      onSelectOption = { onSelectMode(BulkSeparatorMode.fromId(it)) },
    )
  }
}

/** Small live example showing how raw pasted text turns into query chips under [separatorMode]. */
@Composable
internal fun BulkLivePreviewCard(
  separatorMode: BulkSeparatorMode,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val rawSample =
    when (separatorMode) {
      BulkSeparatorMode.SMART ->
        "- Daft Punk Instant Crush\nNujabes Feather, Khruangbin Time; Tycho Awake"
      BulkSeparatorMode.NEWLINE_ONLY -> "- Daft Punk, Instant Crush\nNujabes - Feather"
      BulkSeparatorMode.COMMA_ONLY -> "Daft Punk Instant Crush, Nujabes Feather; Khruangbin Time"
    }
  val parsed = separatorMode.parse(rawSample)

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = colors.surfaceContainerLow,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.onboarding_separator_preview_label),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = colors.onSurface,
        )
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = colors.secondaryContainer,
        ) {
          Text(
            text =
              pluralStringResource(
                R.plurals.onboarding_separator_preview_count,
                parsed.size,
                parsed.size,
              ),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = rawSample,
          style = MaterialTheme.typography.bodySmall,
          color = colors.onSurfaceVariant,
          modifier = Modifier.padding(12.dp),
        )
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        parsed.forEach { query ->
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
          ) {
            Text(
              text = query,
              maxLines = 1,
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }
    }
  }
}

@Preview(name = "Separator step light", showBackground = true)
@Composable
private fun PreviewSeparatorStepLight() {
  AppTheme(darkTheme = false) {
    BulkSeparatorStepContent(
      selectedMode = BulkSeparatorMode.SMART,
      onSelectMode = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(
  name = "Live preview card dark",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewBulkLivePreviewDark() {
  AppTheme(darkTheme = true) {
    BulkLivePreviewCard(
      separatorMode = BulkSeparatorMode.NEWLINE_ONLY,
      modifier = Modifier.padding(16.dp),
    )
  }
}
