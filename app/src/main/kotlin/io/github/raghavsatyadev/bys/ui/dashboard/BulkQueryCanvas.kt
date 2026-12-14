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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.luminousEnergyBorder
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.components.ShapeIcon
import io.github.raghavsatyadev.bys.ui.theme.AppTheme

/** Splits pasted or typed bulk text into cleaned, deduplicated song queries. */
internal fun parseBulkQueries(raw: String): List<String> =
  raw
    .split('\n', '\r', ',', ';')
    .map { it.trim().trimStart('-', '*', '•', ' ').trim() }
    .filter { it.isNotEmpty() }
    .distinct()

/**
 * Open ambient canvas for bulk YouTube queries: pasting or typing turns lines into interactive
 * editable chips immediately, with a hue-shifted luminous active ring derived from BYS's seed hue.
 */
@Composable
internal fun BulkQueryCanvas(
  searching: Boolean,
  onQueueQueries: (List<String>) -> Unit,
  onOpenSearch: () -> Unit,
  modifier: Modifier = Modifier,
  initialQueries: List<String> = emptyList(),
) {
  val scheme = MaterialTheme.colorScheme
  val haptic = LocalHapticFeedback.current
  @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current

  var queries by remember { mutableStateOf(initialQueries) }
  var draft by remember { mutableStateOf("") }
  var focused by remember { mutableStateOf(false) }

  fun absorbText(raw: String) {
    val parsed = parseBulkQueries(raw)
    if (parsed.isEmpty()) return
    queries = (queries + parsed).distinct()
    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
  }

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
      }

      OutlinedTextField(
        value = draft,
        onValueChange = { incoming ->
          if (incoming.contains('\n') || incoming.contains(',') || incoming.contains(';')) {
            absorbText(incoming)
            draft = ""
          } else {
            draft = incoming
          }
        },
        placeholder = { Text(stringResource(R.string.bulk_canvas_placeholder)) },
        singleLine = false,
        maxLines = 3,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions =
          KeyboardActions(
            onDone = {
              absorbText(draft)
              draft = ""
            }
          ),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = scheme.surfaceContainerLowest,
            unfocusedContainerColor = scheme.surfaceContainerLowest.copy(alpha = 0.72f),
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
                // Tap a chip to edit it inline in the input field.
                queries = queries - query
                draft = query
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
              },
              label = { Text(query, maxLines = 1) },
              trailingIcon = {
                Icon(
                  painterResource(R.drawable.ic_close),
                  contentDescription = stringResource(R.string.remove_query_cd, query),
                  modifier =
                    Modifier.size(16.dp).clickable {
                      queries = queries - query
                      haptic.performHapticFeedback(HapticFeedbackType.Reject)
                    },
                )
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

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (queries.isNotEmpty() || draft.isNotBlank()) {
          Button(
            onClick = {
              val all = (queries + parseBulkQueries(draft)).distinct()
              if (all.isNotEmpty()) {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onQueueQueries(all)
                queries = emptyList()
                draft = ""
              }
            },
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              painterResource(R.drawable.ic_search),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            val total = (queries + parseBulkQueries(draft)).distinct().size
            Text(
              pluralStringResource(R.plurals.search_songs_count, total, total),
              modifier = Modifier.padding(start = 8.dp),
            )
          }
        } else {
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
              modifier = Modifier.size(18.dp),
            )
            Text(stringResource(R.string.paste_list), modifier = Modifier.padding(start = 6.dp))
          }
          TextButton(onClick = onOpenSearch, shapes = ButtonDefaults.shapes()) {
            Icon(
              painterResource(R.drawable.ic_upload),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Text(stringResource(R.string.import_json), modifier = Modifier.padding(start = 6.dp))
          }
        }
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
      onQueueQueries = {},
      onOpenSearch = {},
      initialQueries = listOf("Daft Punk Instant Crush", "Nujabes Feather", "Khruangbin Time"),
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Preview(
  name = "Dark - Searching",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewBulkQueryCanvasDark() {
  AppTheme(darkTheme = true) {
    BulkQueryCanvas(
      searching = true,
      onQueueQueries = {},
      onOpenSearch = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}
