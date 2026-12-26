@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package io.github.raghavsatyadev.bys.ui.dashboard

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.onboarding.BulkSeparatorMode
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import kotlinx.coroutines.delay

private const val CHIP_STAGGER_STEP_MILLIS = 40
private const val CHIP_STAGGER_MAX_DELAY_MILLIS = 240
private const val MAX_COLLAPSED_CHIPS = 12

/** Delay of the chip at [rank] in a freshly added batch: capped, so a long paste never drags. */
internal fun chipDelayMillis(rank: Int): Int =
  (rank.coerceAtLeast(0) * CHIP_STAGGER_STEP_MILLIS).coerceAtMost(CHIP_STAGGER_MAX_DELAY_MILLIS)

/**
 * The parsed song chips of the bulk canvas. Songs that are new since the last composition (a paste,
 * a typed line) pop in one after another; chips that were already there never replay.
 */
@Composable
internal fun BulkQueryChips(
  queries: List<String>,
  draft: String,
  separatorMode: BulkSeparatorMode,
  onQueriesChange: (List<String>) -> Unit,
  onDraftChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  val haptic = LocalHapticFeedback.current
  var expanded by rememberSaveable { mutableStateOf(false) }
  var lastNonEmpty by remember { mutableStateOf(queries) }
  // Chips restored with the screen are "seen" already; only later arrivals play the entrance.
  val seen = remember { HashSet(queries) }
  val fresh = queries.filter { it !in seen }
  val freshRanks = fresh.withIndex().associate { it.value to it.index }
  SideEffect {
    if (queries.isNotEmpty()) lastNonEmpty = queries
    seen.retainAll(queries.toSet())
    seen.addAll(queries)
  }
  LaunchedEffect(queries.size <= MAX_COLLAPSED_CHIPS) {
    if (queries.size <= MAX_COLLAPSED_CHIPS) expanded = false
  }

  val active = queries.isNotEmpty()
  val displayQueries = if (active) queries else lastNonEmpty
  val visibleQueries =
    if (expanded || displayQueries.size <= MAX_COLLAPSED_CHIPS) displayQueries
    else displayQueries.take(MAX_COLLAPSED_CHIPS)
  val hiddenCount = (displayQueries.size - visibleQueries.size).coerceAtLeast(0)

  AnimatedVisibility(
    visible = active,
    modifier = modifier,
    enter = fadeIn() + expandVertically(),
    exit = fadeOut() + shrinkVertically(),
  ) {
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      visibleQueries.forEach { query ->
        key(query) {
          ChipEntrance(rank = freshRanks[query] ?: -1) {
            InputChip(
              selected = true,
              enabled = active,
              onClick = {
                if (!active) return@InputChip
                val fromDraft = parseBulkQueries(draft, separatorMode)
                onQueriesChange((queries - query + fromDraft).distinct())
                onDraftChange(query)
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
              },
              label = { Text(query, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              trailingIcon = {
                Box(
                  modifier =
                    Modifier.minimumInteractiveComponentSize().clickable(
                      enabled = active,
                      role = Role.Button,
                    ) {
                      onQueriesChange(queries - query)
                      haptic.performHapticFeedback(HapticFeedbackType.Reject)
                    },
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.remove_query_cd, query),
                    modifier = Modifier.size(16.dp),
                  )
                }
              },
              colors =
                InputChipDefaults.inputChipColors(
                  selectedContainerColor = scheme.primaryContainer,
                  selectedLabelColor = scheme.onPrimaryContainer,
                  selectedTrailingIconColor = scheme.onPrimaryContainer,
                  disabledSelectedContainerColor = scheme.primaryContainer,
                  disabledLabelColor = scheme.onPrimaryContainer,
                  disabledTrailingIconColor = scheme.onPrimaryContainer,
                ),
            )
          }
        }
      }
      if (displayQueries.size > MAX_COLLAPSED_CHIPS) {
        AssistChip(
          enabled = active,
          onClick = {
            if (!active) return@AssistChip
            expanded = !expanded
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
          },
          label = {
            Text(
              text =
                if (expanded) stringResource(R.string.show_less)
                else stringResource(R.string.chips_more_count, hiddenCount),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
        )
      }
    }
  }
}

/**
 * A quick pop-in for one chip, [rank] steps after the first of its batch. A negative [rank] means
 * the chip is not new: it is simply there. Takes no input of its own, so taps are never held up.
 */
@Composable
private fun ChipEntrance(rank: Int, content: @Composable () -> Unit) {
  val play = remember { rank >= 0 } && animationsEnabled() && !LocalInspectionMode.current
  val progress = remember { Animatable(if (play) 0f else 1f) }
  LaunchedEffect(Unit) {
    if (progress.value < 1f) {
      delay(chipDelayMillis(rank).toLong())
      progress.animateTo(1f, AppMotion.spatial(fast = true))
    }
  }
  val lift = with(LocalDensity.current) { 10.dp.toPx() }
  Box(
    Modifier.graphicsLayer {
      val p = progress.value
      alpha = p.coerceIn(0f, 1f)
      val s = 0.8f + 0.2f * p
      scaleX = s
      scaleY = s
      translationY = (1f - p) * lift
    }
  ) {
    content()
  }
}

@Preview(name = "Chips light", showBackground = true)
@Composable
private fun PreviewBulkQueryChipsLight() {
  AppTheme(darkTheme = false) {
    BulkQueryChips(
      queries = listOf("Daft Punk Instant Crush", "Nujabes Feather", "Khruangbin Time"),
      draft = "",
      separatorMode = BulkSeparatorMode.SMART,
      onQueriesChange = {},
      onDraftChange = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(name = "Chips dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewBulkQueryChipsDark() {
  AppTheme(darkTheme = true) {
    BulkQueryChips(
      queries = listOf("Daft Punk Instant Crush", "Nujabes Feather", "Khruangbin Time"),
      draft = "",
      separatorMode = BulkSeparatorMode.SMART,
      onQueriesChange = {},
      onDraftChange = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}
