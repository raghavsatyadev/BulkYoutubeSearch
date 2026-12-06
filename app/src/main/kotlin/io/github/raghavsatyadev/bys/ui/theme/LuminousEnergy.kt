package io.github.raghavsatyadev.bys.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shifts [this] color's hue by [hueDeltaDegrees] and lifts lightness slightly so bright highlights
 * step into a warm neighboring hue instead of a flat chalky tint.
 */
fun Color.hueShiftedLuminance(hueDeltaDegrees: Float = 16f, lightnessLift: Float = 0.08f): Color {
  val hsl = FloatArray(3)
  val hsv = FloatArray(3)
  AndroidColor.colorToHSV(toArgb(), hsv)
  val h = (hsv[0] + hueDeltaDegrees + 360f) % 360f
  val s = (hsv[1] * 0.92f).coerceIn(0f, 1f)
  val v = (hsv[2] + lightnessLift).coerceIn(0f, 1f)
  hsl[0] = h
  hsl[1] = s
  hsl[2] = v
  return Color(AndroidColor.HSVToColor((alpha * 255).toInt().coerceIn(0, 255), hsl))
}

/**
 * Draws a calm, hue-shifted translucent wash and sweeping luminous border derived from [seedColor].
 * Strictly gated by [animationsEnabled]: falls back to a static hue-shifted ring when animations
 * are off or [active] is false.
 */
fun Modifier.luminousEnergySurface(
  active: Boolean,
  seedColor: Color,
  cornerRadius: Dp = 28.dp,
  strokeWidth: Dp = 1.75.dp,
): Modifier = composed {
  val animate = active && animationsEnabled()
  val warmNeighbor = remember(seedColor) { seedColor.hueShiftedLuminance(18f, 0.10f) }
  val coolNeighbor = remember(seedColor) { seedColor.hueShiftedLuminance(-14f, 0.06f) }

  val phase =
    if (animate) {
      val transition = rememberInfiniteTransition(label = "luminous_energy")
      val value by
        transition.animateFloat(
          initialValue = 0f,
          targetValue = (2.0 * Math.PI).toFloat(),
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 3600, easing = LinearEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "luminous_phase",
        )
      value
    } else {
      0.6f
    }

  drawWithCache {
    val radiusPx = cornerRadius.toPx()
    val strokePx = strokeWidth.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    val washAlpha = if (active) 0.12f else 0.05f
    val borderAlpha = if (active) 0.72f else 0.24f

    onDrawWithContent {
      val dx = cos(phase) * size.width * 0.45f
      val dy = sin(phase) * size.height * 0.45f
      val center = Offset(size.width * 0.5f, size.height * 0.5f)
      val start = Offset(center.x - dx, center.y - dy)
      val end = Offset(center.x + dx, center.y + dy)

      // Translucent "1 + 1 = 3" layered surface wash
      drawRoundRect(
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                seedColor.copy(alpha = washAlpha),
                warmNeighbor.copy(alpha = washAlpha * 0.75f),
                Color.Transparent,
              ),
            start = start,
            end = end,
          ),
        cornerRadius = corner,
      )

      drawContent()

      drawRoundRect(
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                warmNeighbor.copy(alpha = borderAlpha),
                seedColor.copy(alpha = borderAlpha * 0.65f),
                coolNeighbor.copy(alpha = borderAlpha * 0.35f),
              ),
            start = start,
            end = end,
          ),
        cornerRadius = corner,
        style = Stroke(width = strokePx),
      )
    }
  }
}
