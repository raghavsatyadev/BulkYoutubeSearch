@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.dashboard

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyBar
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySectionHeader
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
import io.github.raghavsatyadev.appkit.motion.animateCountUp
import io.github.raghavsatyadev.appkit.motion.flySource
import io.github.raghavsatyadev.appkit.motion.flyTarget
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.components.FOUND_HERO_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.IMPORT_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.MANAGE_KEYS_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.REMAINING_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.REVIEW_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.ShapeIcon
import io.github.raghavsatyadev.bys.ui.components.StatusPill
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import kotlin.math.roundToLong

/**
 * Compact Borealis library progress row tucked cleanly below the Hero search canvas: one tap to
 * browse found videos or inspect the active search queue, without competing with the primary CTA.
 */
@Composable
internal fun CompactLibrarySummaryStrip(
  found: Long,
  remaining: Long,
  searching: Boolean,
  onFoundClick: () -> Unit,
  onRemainingClick: () -> Unit,
  modifier: Modifier = Modifier,
  stopped: Long = 0L,
) {
  val total = found + remaining
  val shownFound = rememberFlownFoundCount(found, remaining)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      CompactMetricChip(
        value = shownFound,
        countUp = true,
        label = stringResource(R.string.found),
        painter = painterResource(R.drawable.ic_library_music),
        hue = EnergyHue.Emerald,
        glow = found > 0L,
        onClick = onFoundClick,
        modifier =
          Modifier.weight(1f)
            .fillMaxHeight()
            .sharedContainer(FOUND_HERO_CONTAINER)
            .flyTarget(FOUND_FLY_TARGET),
      )
      CompactMetricChip(
        value = remaining,
        label = stringResource(R.string.remaining),
        painter = painterResource(R.drawable.ic_search),
        hue = if (searching) EnergyHue.Coral else EnergyHue.Gold,
        glow = searching || remaining > 0L,
        badge =
          when {
            searching -> stringResource(R.string.searching_now)
            stopped > 0L -> stringResource(R.string.stopped_badge, stopped.toInt())
            else -> null
          },
        onClick = onRemainingClick,
        modifier =
          Modifier.weight(1f)
            .fillMaxHeight()
            .sharedContainer(REMAINING_CONTAINER)
            .flySource(QUEUE_FLY_SOURCE),
      )
    }

    if (total > 0L) {
      EnergyBar(
        progress = { (found.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
        hue = EnergyHue.Emerald,
        thickness = 8.dp,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun CompactMetricChip(
  value: Long,
  label: String,
  painter: Painter,
  hue: EnergyHue,
  glow: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badge: String? = null,
  countUp: Boolean = false,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val accentInk = if (dark) hue.darkInk else hue.ink
  // The Found figure rolls to each new real value; the queue figure is always exact.
  val rolling by animateCountUp(value.toDouble())
  val shownValue = if (countUp) rolling.roundToLong() else value
  GlassPanel(
    onClick = onClick,
    shape = RoundedCornerShape(22.dp),
    hue = if (glow) hue else null,
    glow = { if (glow) 0.45f else 0f },
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        painter = painter,
        contentDescription = null,
        tint = accentInk,
        modifier = Modifier.size(22.dp),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = shownValue.toString(),
          style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
          fontWeight = FontWeight.Bold,
          color = scheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = scheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val hasBadge = !badge.isNullOrBlank()
        StatusPill(
          text = badge.orEmpty().ifBlank { " " },
          hue = hue,
          filled = hasBadge,
          modifier =
            Modifier.padding(top = 4.dp)
              .graphicsLayer { alpha = if (hasBadge) 1f else 0f }
              .then(if (hasBadge) Modifier else Modifier.clearAndSetSemantics {}),
        )
      }
    }
  }
}

/**
 * Clean Borealis secondary workspace strip keeping JSON import/export, side-by-side Review, and API
 * key management one tap away without crowding the primary search canvas.
 */
@Composable
internal fun SecondaryToolsStrip(
  keysCount: Int,
  reviewSummary: String,
  onOpenSearch: () -> Unit,
  onReview: () -> Unit,
  onManageKeys: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    EnergySectionHeader(
      title = stringResource(R.string.workspace_tools),
      hue = LocalAppEnergyHue.current,
    )
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      CompactToolTile(
        title = stringResource(R.string.import_export),
        subtitle = stringResource(R.string.import_json),
        painter = painterResource(R.drawable.ic_upload),
        hue = EnergyHue.Coral,
        onClick = onOpenSearch,
        modifier = Modifier.weight(1f).fillMaxHeight().sharedContainer(IMPORT_CONTAINER),
      )
      CompactToolTile(
        title = stringResource(R.string.review_short),
        subtitle = reviewSummary,
        painter = painterResource(R.drawable.ic_compare),
        hue = EnergyHue.Violet,
        onClick = onReview,
        modifier = Modifier.weight(1f).fillMaxHeight().sharedContainer(REVIEW_CONTAINER),
      )
      CompactToolTile(
        title = stringResource(R.string.api_keys_short),
        subtitle = pluralStringResource(R.plurals.keys_count, keysCount, keysCount),
        painter = painterResource(R.drawable.ic_key),
        hue = EnergyHue.Gold,
        onClick = onManageKeys,
        modifier = Modifier.weight(1f).fillMaxHeight().sharedContainer(MANAGE_KEYS_CONTAINER),
      )
    }
  }
}

@Composable
private fun CompactToolTile(
  title: String,
  subtitle: String,
  painter: Painter,
  hue: EnergyHue,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  GlassPanel(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ShapeIcon(
        painter = painter,
        container = hue.core.copy(alpha = if (dark) 0.18f else 0.12f),
        content = if (dark) hue.darkInk else hue.ink,
        shape = MaterialShapes.Pill,
        size = 34.dp,
      )
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = scheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Preview(name = "Compact strips light", showBackground = true)
@Composable
private fun PreviewDashboardStripsLight() {
  AppTheme(darkTheme = false) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      CompactLibrarySummaryStrip(
        found = 412L,
        remaining = 38L,
        searching = false,
        onFoundClick = {},
        onRemainingClick = {},
      )
      SecondaryToolsStrip(
        keysCount = 3,
        reviewSummary = "128 of 412",
        onOpenSearch = {},
        onReview = {},
        onManageKeys = {},
      )
    }
  }
}

@Preview(
  name = "Compact strips dark",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewDashboardStripsDark() {
  AppTheme(darkTheme = true) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      CompactLibrarySummaryStrip(
        found = 124L,
        remaining = 86L,
        searching = true,
        onFoundClick = {},
        onRemainingClick = {},
      )
      SecondaryToolsStrip(
        keysCount = 2,
        reviewSummary = "19 of 124",
        onOpenSearch = {},
        onReview = {},
        onManageKeys = {},
      )
    }
  }
}
