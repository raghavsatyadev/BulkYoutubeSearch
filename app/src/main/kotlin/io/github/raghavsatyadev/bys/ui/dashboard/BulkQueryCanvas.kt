@file:OptIn(
  ExperimentalLayoutApi::class,
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
)

package io.github.raghavsatyadev.bys.ui.dashboard

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyChip
import io.github.raghavsatyadev.appkit.energy.EnergyCometPill
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.FourPointSparkIcon
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.filamentPill
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.onboarding.BulkSeparatorMode
import io.github.raghavsatyadev.bys.ui.theme.AppTheme

/** Splits pasted or typed bulk text into cleaned, deduplicated song queries. */
internal fun parseBulkQueries(
  raw: String,
  mode: BulkSeparatorMode = BulkSeparatorMode.SMART,
): List<String> = mode.parse(raw)

/**
 * Hero Borealis bulk-search focus card: Coral horizon aurora, BYS's single four-colour AI filament
 * input box (`cornerRadius = 22.dp`), 1-tap "Paste", inline separator mode pill, and luminous
 * Coral-to-rose "Search All" CTA.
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
  val appHue = LocalAppEnergyHue.current
  val dark = isDarkEnergy
  val haptic = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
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

  GlassPanel(
    shape = RoundedCornerShape(28.dp),
    hue = appHue,
    glow = { if (isActive) 0.58f else 0.36f },
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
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
          EnergyCometPill(
            text = stringResource(R.string.searching_now),
            active = true,
            hue = appHue,
          )
        }
      }

      if (keysCount == 0) {
        GlassPanel(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              painterResource(R.drawable.ic_key),
              contentDescription = null,
              tint = if (dark) EnergyHue.Gold.darkInk else EnergyHue.Gold.ink,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.add_key_banner_title),
              style = MaterialTheme.typography.labelLarge,
              modifier = Modifier.weight(1f),
            )
            EnergyGhostButton(onClick = onManageKeys, hue = EnergyHue.Gold) {
              Text(stringResource(R.string.add_key_banner_action))
            }
          }
        }
      }

      // BYS's single four-colour AI filament writing surface (22dp rounded rect for multiline)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .filamentPill(continuous = true, cornerRadius = 22.dp)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FourPointSparkIcon(
          size = 18.dp,
          spectral = true,
          spinDegPerSec = if (searching) 64f else 0f,
          modifier = Modifier.padding(top = 2.dp),
        )
        Box(modifier = Modifier.weight(1f).heightIn(min = 76.dp)) {
          val placeholderText = stringResource(R.string.bulk_canvas_placeholder)
          BasicTextField(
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
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
            cursorBrush = SolidColor(if (dark) appHue.darkInk else appHue.ink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            keyboardActions =
              KeyboardActions(
                onDone = {
                  absorbText(draft)
                  onDraftChange("")
                }
              ),
            decorationBox = { innerTextField ->
              Box(modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp)) {
                if (draft.isEmpty()) {
                  Text(
                    text = placeholderText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.78f),
                    modifier = Modifier.clearAndSetSemantics {},
                  )
                }
                innerTextField()
              }
            },
            modifier =
              Modifier.fillMaxWidth()
                .heightIn(min = 76.dp)
                .semantics { contentDescription = placeholderText }
                .onFocusChanged { focused = it.isFocused },
          )
        }
      }

      BulkQueryChips(
        queries = queries,
        draft = draft,
        separatorMode = separatorMode,
        onQueriesChange = onQueriesChange,
        onDraftChange = onDraftChange,
      )

      // 1-tap clipboard paste + separator mode pill
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
      ) {
        EnergySecondaryButton(
          onClick = {
            val clip = clipboard.getText()?.text.orEmpty()
            if (clip.isNotBlank()) absorbText(clip)
          }
        ) {
          Icon(
            painterResource(R.drawable.ic_copy),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.paste_from_clipboard))
        }
        val modeCd = stringResource(R.string.separator_mode_cd, separatorMode.shortLabel)
        EnergyChip(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onCycleSeparatorMode()
          },
          selected = false,
          modifier = Modifier.semantics { contentDescription = modeCd },
        ) {
          Text(separatorMode.shortLabel, maxLines = 1)
        }
      }

      // Dominant primary CTA: Search All
      EnergyButton(
        onClick = {
          val all = (queries + parseBulkQueries(draft, separatorMode)).distinct()
          if (all.isNotEmpty()) {
            focusManager.clearFocus()
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onQueueQueries(all)
            onQueriesChange(emptyList())
            onDraftChange("")
          }
        },
        enabled = pendingTotal > 0 && keysCount > 0,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
      ) {
        Icon(
          painterResource(R.drawable.ic_search),
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text =
            if (pendingTotal > 0) {
              pluralStringResource(R.plurals.search_songs_count, pendingTotal, pendingTotal)
            } else {
              stringResource(R.string.search_all_cta)
            },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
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
