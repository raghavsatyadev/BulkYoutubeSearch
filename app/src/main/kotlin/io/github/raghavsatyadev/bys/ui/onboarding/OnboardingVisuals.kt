@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.onboarding

import android.content.res.Configuration
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.bys.ui.theme.AppTheme

/**
 * Animated Canvas graphic showing a pasted list of song titles flowing through a central search
 * pulse hub and fanning out into matched YouTube video cards.
 */
@Composable
fun BulkPipelineGraphic(modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  val phase =
    if (animationsEnabled()) {
      val transition = rememberInfiniteTransition(label = "bulkPipeline")
      val value by
        transition.animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec = infiniteRepeatable(tween(durationMillis = 3200, easing = LinearEasing)),
          label = "pipelinePhase",
        )
      value
    } else {
      0.45f
    }

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    val centerY = h * 0.5f
    val hubCenter = Offset(w * 0.5f, centerY)
    val hubRadius = (minOf(w, h) * 0.16f).coerceIn(18.dp.toPx(), 34.dp.toPx())

    val leftX = w * 0.08f
    val leftW = w * 0.24f
    val rightX = w * 0.68f
    val rightW = w * 0.24f
    val rowYs = listOf(h * 0.24f, h * 0.5f, h * 0.76f)
    val pillH = (h * 0.14f).coerceIn(14.dp.toPx(), 24.dp.toPx())

    rowYs.forEachIndexed { idx, y ->
      val lineStart = Offset(leftX + leftW + 4.dp.toPx(), y)
      val lineEnd = Offset(rightX - 4.dp.toPx(), y)
      val leftPath =
        Path().apply {
          moveTo(lineStart.x, lineStart.y)
          cubicTo(
            w * 0.39f,
            lineStart.y,
            w * 0.40f,
            centerY,
            hubCenter.x - hubRadius,
            centerY,
          )
        }
      drawPath(
        path = leftPath,
        color = colors.primary.copy(alpha = 0.28f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
      )

      val rightPath =
        Path().apply {
          moveTo(hubCenter.x + hubRadius, centerY)
          cubicTo(w * 0.60f, centerY, w * 0.61f, lineEnd.y, lineEnd.x, lineEnd.y)
        }
      drawPath(
        path = rightPath,
        color = colors.tertiary.copy(alpha = 0.32f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
      )

      // Left input query pill
      drawRoundRect(
        color = colors.surfaceContainerHighest,
        topLeft = Offset(leftX, y - pillH / 2f),
        size = Size(leftW, pillH),
        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
      )
      drawRoundRect(
        color = colors.primary.copy(alpha = 0.55f),
        topLeft = Offset(leftX + 6.dp.toPx(), y - 2.dp.toPx()),
        size = Size(leftW * (0.55f + 0.12f * idx), 4.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
      )

      // Right matched YouTube result card
      val cardColor = if (idx == 1) colors.secondaryContainer else colors.primaryContainer
      drawRoundRect(
        color = cardColor,
        topLeft = Offset(rightX, y - pillH * 0.65f),
        size = Size(rightW, pillH * 1.3f),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
      )
      // Tiny play triangle inside result card
      val playLeft = rightX + 8.dp.toPx()
      val playSize = 5.dp.toPx()
      val triangle =
        Path().apply {
          moveTo(playLeft, y - playSize)
          lineTo(playLeft + playSize * 1.6f, y)
          lineTo(playLeft, y + playSize)
          close()
        }
      drawPath(path = triangle, color = colors.primary)
      drawRoundRect(
        color = colors.onPrimaryContainer.copy(alpha = 0.45f),
        topLeft = Offset(playLeft + playSize * 2.5f, y - 2.dp.toPx()),
        size = Size(rightW * 0.42f, 4.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
      )

      // Animated traveling pulse dot
      val dotPhase = (phase + idx * 0.33f) % 1f
      val dotX = leftX + leftW + (rightX - (leftX + leftW)) * dotPhase
      val towardCenter = if (dotPhase < 0.5f) dotPhase * 2f else (1f - dotPhase) * 2f
      val dotY = y + (centerY - y) * towardCenter
      drawCircle(
        color = if (dotPhase < 0.5f) colors.primary else colors.tertiary,
        radius = 4.dp.toPx(),
        center = Offset(dotX, dotY),
      )
    }

    // Pulsing outer ring around central search hub
    val ringScale = 1f + 0.38f * phase
    drawCircle(
      color = colors.primary.copy(alpha = (1f - phase) * 0.4f),
      radius = hubRadius * ringScale,
      center = hubCenter,
      style = Stroke(width = 2.dp.toPx()),
    )

    // Central search hub
    drawCircle(color = colors.primary, radius = hubRadius, center = hubCenter)
    // Play/search glyph inside hub
    val iconR = hubRadius * 0.38f
    val hubPlay =
      Path().apply {
        moveTo(hubCenter.x - iconR * 0.6f, hubCenter.y - iconR)
        lineTo(hubCenter.x + iconR * 1.1f, hubCenter.y)
        lineTo(hubCenter.x - iconR * 0.6f, hubCenter.y + iconR)
        close()
      }
    drawPath(path = hubPlay, color = colors.onPrimary)
  }
}

/**
 * Interactive mini-preview demonstrating how raw pasted text turns into clean, searchable chips
 * under the user's chosen [separatorMode].
 */
@Composable
fun BulkLivePreviewCard(
  separatorMode: BulkSeparatorMode,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val rawSample =
    when (separatorMode) {
      BulkSeparatorMode.SMART -> "Daft Punk Instant Crush\nNujabes Feather, Khruangbin Time"
      BulkSeparatorMode.NEWLINE_ONLY ->
        "Daft Punk - Instant Crush\nNujabes - Feather\nKhruangbin - Time"
      BulkSeparatorMode.COMMA_ONLY -> "Daft Punk Instant Crush, Nujabes Feather, Khruangbin Time"
    }
  val parsed = separatorMode.parse(rawSample)

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Live parser preview",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = colors.onSurface,
      )
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.secondaryContainer,
      ) {
        Text(
          text = "${parsed.size} queries detected",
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
        AssistChip(
          onClick = {},
          label = {
            Text(text = query, maxLines = 1, style = MaterialTheme.typography.labelMedium)
          },
        )
      }
    }
  }
}

@Preview(name = "Pipeline graphic light", showBackground = true)
@Composable
private fun PreviewBulkPipelineLight() {
  AppTheme(darkTheme = false) {
    BulkPipelineGraphic(modifier = Modifier.fillMaxWidth().height(180.dp).padding(16.dp))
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
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
      BulkLivePreviewCard(
        separatorMode = BulkSeparatorMode.SMART,
        modifier = Modifier.padding(16.dp),
      )
    }
  }
}
