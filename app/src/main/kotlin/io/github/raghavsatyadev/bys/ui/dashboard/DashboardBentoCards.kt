@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.dashboard

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
 * Compact library progress row tucked cleanly below the Hero search canvas: one tap to browse found
 * videos or inspect the active search queue, without competing with the primary CTA.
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
  val scheme = MaterialTheme.colorScheme
  val total = found + remaining
  val shownFound = rememberFlownFoundCount(found, remaining)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      CompactMetricChip(
        value = shownFound,
        countUp = true,
        label = stringResource(R.string.found),
        painter = painterResource(R.drawable.ic_library_music),
        container = scheme.secondaryContainer,
        onContainer = scheme.onSecondaryContainer,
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
        container = scheme.surfaceContainerHigh,
        onContainer = scheme.onSurface,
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
      Row(
        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        if (found > 0L) {
          Box(Modifier.weight(found.toFloat()).fillMaxHeight().background(scheme.secondary))
        }
        if (remaining > 0L) {
          Box(Modifier.weight(remaining.toFloat()).fillMaxHeight().background(scheme.tertiary))
        }
      }
    }
  }
}

@Composable
private fun CompactMetricChip(
  value: Long,
  label: String,
  painter: Painter,
  container: Color,
  onContainer: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badge: String? = null,
  countUp: Boolean = false,
) {
  val scheme = MaterialTheme.colorScheme
  // The Found figure rolls to each new real value; the queue figure is always exact.
  val rolling by animateCountUp(value.toDouble())
  val shownValue = if (countUp) rolling.roundToLong() else value
  Surface(
    onClick = onClick,
    shape = MaterialTheme.shapes.large,
    color = container,
    contentColor = onContainer,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(painter = painter, contentDescription = null, modifier = Modifier.size(20.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = shownValue.toString(),
          style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = onContainer,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val hasBadge = !badge.isNullOrBlank()
        StatusPill(
          text = badge.orEmpty().ifBlank { " " },
          container = scheme.primaryContainer,
          content = scheme.onPrimaryContainer,
          modifier =
            Modifier.padding(top = 2.dp)
              .graphicsLayer { alpha = if (hasBadge) 1f else 0f }
              .then(if (hasBadge) Modifier else Modifier.clearAndSetSemantics {}),
        )
      }
    }
  }
}

/**
 * Clean secondary workspace strip keeping JSON import/export, side-by-side Review, and API key
 * management one tap away without crowding the primary search canvas.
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
  val scheme = MaterialTheme.colorScheme
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = stringResource(R.string.workspace_tools),
      style = MaterialTheme.typography.labelLarge,
      color = scheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 4.dp),
    )
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      CompactToolTile(
        title = stringResource(R.string.import_export),
        subtitle = stringResource(R.string.import_json),
        painter = painterResource(R.drawable.ic_upload),
        iconContainer = scheme.primaryContainer,
        iconContent = scheme.onPrimaryContainer,
        onClick = onOpenSearch,
        modifier = Modifier.weight(1f).fillMaxHeight().sharedContainer(IMPORT_CONTAINER),
      )
      CompactToolTile(
        title = stringResource(R.string.review_short),
        subtitle = reviewSummary,
        painter = painterResource(R.drawable.ic_compare),
        iconContainer = scheme.errorContainer,
        iconContent = scheme.onErrorContainer,
        onClick = onReview,
        modifier = Modifier.weight(1f).fillMaxHeight().sharedContainer(REVIEW_CONTAINER),
      )
      CompactToolTile(
        title = stringResource(R.string.api_keys_short),
        subtitle = pluralStringResource(R.plurals.keys_count, keysCount, keysCount),
        painter = painterResource(R.drawable.ic_key),
        iconContainer = scheme.tertiaryContainer,
        iconContent = scheme.onTertiaryContainer,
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
  iconContainer: Color,
  iconContent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  Surface(
    onClick = onClick,
    shape = MaterialTheme.shapes.large,
    color = scheme.surfaceContainerLow,
    contentColor = scheme.onSurface,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ShapeIcon(
        painter = painter,
        container = iconContainer,
        content = iconContent,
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
