@file:OptIn(
  ExperimentalLayoutApi::class,
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
)

package io.github.raghavsatyadev.bys.ui.dashboard

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.luminousEnergyBorder
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.components.ShapeIcon
import io.github.raghavsatyadev.bys.ui.onboarding.BulkSeparatorMode
import io.github.raghavsatyadev.bys.ui.theme.AppTheme

/** Splits pasted or typed bulk text into cleaned, deduplicated song queries. */
internal fun parseBulkQueries(
  raw: String,
  mode: BulkSeparatorMode = BulkSeparatorMode.SMART,
): List<String> = mode.parse(raw)

/**
 * Hero bulk-search focus card: pasting or typing turns lines into editable chips immediately, with
 * 1-tap "Paste", inline separator mode toggle, and one prominent "Search All" CTA.
 */
@Composable
internal fun BulkQueryCanvas(
  searching: Boolean,
  keysCount: Int,
  separatorMode: BulkSeparatorMode,
  onCycleSeparatorMode: () -> Unit,
  onQueueQueries: (List<String>) -> Unit,
  onManageKeys: () -> Unit,
  modifier: Modifier = Modifier,
  queries: List<String> = emptyList(),
  draft: String = "",
  onQueriesChange: (List<String>) -> Unit = {},
  onAddQueries: (List<String>) -> Unit = { onQueriesChange((queries + it).distinct()) },
  onDraftChange: (String) -> Unit = {},
) {
  val scheme = MaterialTheme.colorScheme
  val haptic = LocalHapticFeedback.current
  @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current

  var focused by remember { mutableStateOf(false) }

  fun absorbText(raw: String) {
    val parsed = parseBulkQueries(raw, separatorMode)
    if (parsed.isEmpty()) return
    onAddQueries(parsed)
    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
  }

  val pendingTotal = (queries + parseBulkQueries(draft, separatorMode)).distinct().size
  val isActive = focused || queries.isNotEmpty() || searching

  Surface(
    shape = MaterialTheme.shapes.extraLarge,
    color = scheme.surfaceContainerLow,
    contentColor = scheme.onSurface,
    modifier =
      modifier
        .fillMaxWidth()
        .luminousEnergyBorder(
          active = isActive,
          shape = RoundedCornerShape(28.dp),
          seed = scheme.primary,
        ),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ShapeIcon(
          painter = painterResource(R.drawable.ic_search),
          container = scheme.primary,
          content = scheme.onPrimary,
          shape = MaterialShapes.Cookie9Sided,
          size = 44.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.bulk_canvas_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (queries.isEmpty()) stringResource(R.string.bulk_canvas_subtitle)
              else pluralStringResource(R.plurals.bulk_canvas_ready, queries.size, queries.size),
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = scheme.onSurfaceVariant,
          )
        }
        if (searching) {
          LoadingIndicator(modifier = Modifier.size(24.dp))
        }
      }

      if (keysCount == 0) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = scheme.tertiaryContainer,
          contentColor = scheme.onTertiaryContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              painterResource(R.drawable.ic_key),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.add_key_banner_title),
              style = MaterialTheme.typography.labelLarge,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onManageKeys, shapes = ButtonDefaults.shapes()) {
              Text(stringResource(R.string.add_key_banner_action))
            }
          }
        }
      }

      OutlinedTextField(
        value = draft,
        onValueChange = { incoming ->
          if (separatorMode.hasTriggerDelimiter(incoming)) {
            val (committed, remaining) = separatorMode.splitCommittedAndDraft(incoming)
            if (committed.isNotEmpty()) {
              if (committed.any { it !in queries }) {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
              }
              onAddQueries(committed)
            }
            onDraftChange(remaining)
          } else {
            onDraftChange(incoming)
          }
        },
        placeholder = { Text(stringResource(R.string.bulk_canvas_placeholder)) },
        singleLine = false,
        minLines = 3,
        maxLines = 6,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions =
          KeyboardActions(
            onDone = {
              absorbText(draft)
              onDraftChange("")
            }
          ),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = scheme.surfaceContainerLowest,
            unfocusedContainerColor = scheme.surfaceContainerLowest.copy(alpha = 0.78f),
            focusedBorderColor = scheme.primary,
            unfocusedBorderColor = Color.Transparent,
          ),
        modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
      )

      AnimatedVisibility(
        visible = queries.isNotEmpty(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          queries.forEach { query ->
            InputChip(
              selected = true,
              onClick = {
                val fromDraft = parseBulkQueries(draft, separatorMode)
                onQueriesChange((queries - query + fromDraft).distinct())
                onDraftChange(query)
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
              },
              label = { Text(query, maxLines = 1) },
              trailingIcon = {
                Box(
                  modifier =
                    Modifier.minimumInteractiveComponentSize().clickable(role = Role.Button) {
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
                ),
            )
          }
        }
      }

      // 1-tap clipboard paste chip + separator mode pill (wraps to a second line when the text is
      // large)
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
      ) {
        FilledTonalButton(
          onClick = {
            val clip = clipboard.getText()?.text.orEmpty()
            if (clip.isNotBlank()) absorbText(clip)
          },
          shapes = ButtonDefaults.shapes(),
        ) {
          Icon(
            painterResource(R.drawable.ic_copy),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Text(
            stringResource(R.string.paste_from_clipboard),
            modifier = Modifier.padding(start = 6.dp),
          )
        }
        val modeCd = stringResource(R.string.separator_mode_cd, separatorMode.shortLabel)
        AssistChip(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onCycleSeparatorMode()
          },
          label = { Text(separatorMode.shortLabel, maxLines = 1) },
          modifier = Modifier.semantics { contentDescription = modeCd },
        )
      }

      // Dominant primary CTA: Search All
      Button(
        onClick = {
          val all = (queries + parseBulkQueries(draft, separatorMode)).distinct()
          if (all.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onQueueQueries(all)
            onQueriesChange(emptyList())
            onDraftChange("")
          }
        },
        enabled = pendingTotal > 0 && keysCount > 0,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
      ) {
        Icon(
          painterResource(R.drawable.ic_search),
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text =
            if (pendingTotal > 0) {
              pluralStringResource(R.plurals.search_songs_count, pendingTotal, pendingTotal)
            } else {
              stringResource(R.string.search_all_cta)
            },
          style = MaterialTheme.typography.titleSmall,
          modifier = Modifier.padding(start = 8.dp),
        )
      }
    }
  }
}

@Preview(name = "Light - Populated chips", showBackground = true)
@Composable
private fun PreviewBulkQueryCanvasLight() {
  AppTheme(darkTheme = false) {
    BulkQueryCanvas(
      searching = false,
      keysCount = 2,
      separatorMode = BulkSeparatorMode.SMART,
      onCycleSeparatorMode = {},
      onQueueQueries = {},
      onManageKeys = {},
      queries = listOf("Daft Punk Instant Crush", "Nujabes Feather", "Khruangbin Time"),
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(
  name = "Dark - Searching no keys",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewBulkQueryCanvasDark() {
  AppTheme(darkTheme = true) {
    BulkQueryCanvas(
      searching = true,
      keysCount = 0,
      separatorMode = BulkSeparatorMode.NEWLINE_ONLY,
      onCycleSeparatorMode = {},
      onQueueQueries = {},
      onManageKeys = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}
