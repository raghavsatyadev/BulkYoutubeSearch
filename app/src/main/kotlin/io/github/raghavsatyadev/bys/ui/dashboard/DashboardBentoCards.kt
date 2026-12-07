@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.components.FOUND_HERO_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.REMAINING_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.ShapeIcon
import io.github.raghavsatyadev.bys.ui.components.StatusPill
import io.github.raghavsatyadev.bys.ui.components.sharedContainer
import io.github.raghavsatyadev.bys.ui.theme.AppMotion

/**
 * Open library header + 2-up side-by-side semantic Bento hero tiles (`Found` in emerald container
 * vs `To find` in warm amber container with large tabular numerals) + proportional progress bar.
 */
@Composable
internal fun LibraryHeroBento(
  found: Long,
  remaining: Long,
  searching: Boolean,
  onFoundClick: () -> Unit,
  onRemainingClick: () -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val total = found + remaining

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.library),
        style = MaterialTheme.typography.titleMedium,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.weight(1f),
      )
      if (searching) {
        LoadingIndicator(modifier = Modifier.size(24.dp))
        StatusPill(
          text = stringResource(R.string.searching_now),
          container = scheme.primaryContainer,
          content = scheme.onPrimaryContainer,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      MetricHeroTile(
        value = found,
        label = stringResource(R.string.found),
        painter = painterResource(R.drawable.ic_library_music),
        shape = MaterialShapes.Clover4Leaf,
        container = scheme.secondaryContainer,
        onContainer = scheme.onSecondaryContainer,
        badgeContainer = scheme.secondary,
        badgeContent = scheme.onSecondary,
        onClick = onFoundClick,
        modifier = Modifier.weight(1.12f).fillMaxHeight().sharedContainer(FOUND_HERO_CONTAINER),
      )
      MetricHeroTile(
        value = remaining,
        label = stringResource(R.string.remaining),
        painter = painterResource(R.drawable.ic_search),
        shape = MaterialShapes.Sunny,
        container = scheme.tertiaryContainer,
        onContainer = scheme.onTertiaryContainer,
        badgeContainer = scheme.tertiary,
        badgeContent = scheme.onTertiary,
        onClick = onRemainingClick,
        modifier = Modifier.weight(1f).fillMaxHeight().sharedContainer(REMAINING_CONTAINER),
      )
    }

    if (total > 0L) {
      Row(
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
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
private fun MetricHeroTile(
  value: Long,
  label: String,
  painter: Painter,
  shape: RoundedPolygon,
  container: Color,
  onContainer: Color,
  badgeContainer: Color,
  badgeContent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val fade = AppMotion.dataSpec<Float>()
  Surface(
    onClick = onClick,
    shape = MaterialTheme.shapes.extraLarge,
    color = container,
    contentColor = onContainer,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ShapeIcon(
          painter = painter,
          container = badgeContainer,
          content = badgeContent,
          shape = shape,
          size = 38.dp,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = onContainer.copy(alpha = 0.82f),
        )
      }
      Spacer(Modifier.height(14.dp))
      AnimatedContent(
        targetState = value,
        transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
        label = label,
      ) { count ->
        Text(
          text = count.toString(),
          style = MaterialTheme.typography.displayMedium,
          fontWeight = FontWeight.Bold,
          color = onContainer,
        )
      }
    }
  }
}

/** Dominant primary CTA card for launching a bulk YouTube search. */
@Composable
internal fun PrimarySearchHeroCard(onClick: () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLarge,
    color = scheme.primaryContainer,
    contentColor = scheme.onPrimaryContainer,
  ) {
    Row(
      modifier = Modifier.padding(20.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      ShapeIcon(
        painter = painterResource(R.drawable.ic_search),
        container = scheme.primary,
        content = scheme.onPrimary,
        shape = MaterialShapes.Cookie9Sided,
        size = 56.dp,
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = stringResource(R.string.search_songs),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = scheme.onPrimaryContainer,
        )
        Text(
          text = stringResource(R.string.search_songs_hint),
          style = MaterialTheme.typography.bodyMedium,
          color = scheme.onPrimaryContainer.copy(alpha = 0.82f),
        )
      }
    }
  }
}

/** Half-width Bento tile for secondary destinations (`Found Songs`, `Manage API keys`). */
@Composable
internal fun BentoActionTile(
  title: String,
  subtitle: String,
  painter: Painter,
  iconContainer: Color,
  iconContent: Color,
  shape: RoundedPolygon,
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
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      ShapeIcon(
        painter = painter,
        container = iconContainer,
        content = iconContent,
        shape = shape,
        size = 46.dp,
      )
      Spacer(Modifier.height(16.dp))
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelLarge,
          color = scheme.onSurfaceVariant,
        )
      }
    }
  }
}

/** Compact tertiary action strip for side-by-side YouTube vs local video review. */
@Composable
internal fun CompactReviewStrip(title: String, summary: String, onClick: () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = scheme.surfaceContainerHigh,
    contentColor = scheme.onSurface,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      ShapeIcon(
        painter = painterResource(R.drawable.ic_compare),
        container = scheme.errorContainer,
        content = scheme.onErrorContainer,
        shape = MaterialShapes.Pill,
        size = 44.dp,
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = summary,
          style = MaterialTheme.typography.bodyMedium,
          color = scheme.onSurfaceVariant,
        )
      }
    }
  }
}
