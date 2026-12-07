package io.github.raghavsatyadev.bys.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Shows [text] as a plain tooltip over an icon-only control (long-press on a phone, hover with a
 * mouse). A null or blank [text] shows no tooltip.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconTooltip(text: String?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  TooltipBox(
    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
    tooltip = { if (!text.isNullOrBlank()) PlainTooltip { Text(text) } },
    state = rememberTooltipState(),
    modifier = modifier,
    enableUserInput = !text.isNullOrBlank(),
    content = content,
  )
}
