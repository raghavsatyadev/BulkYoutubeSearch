@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.components

import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdView
import io.github.raghavsatyadev.appkit.energy.EnergyBadge
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.energyTopBarColors
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.support.extensions.ads.AdConsent
import io.github.raghavsatyadev.support.extensions.ads.AdExtensions
import io.github.raghavsatyadev.support.extensions.ads.AdExtensions.loadInterstitialAd
import io.github.raghavsatyadev.support.extensions.ads.AdUtil

/** A flexible Borealis top bar that collapses on scroll; shows a glass back button when set. */
@Composable
fun AppTopBar(
  title: String,
  scrollBehavior: TopAppBarScrollBehavior,
  onBack: (() -> Unit)? = null,
  subtitle: String? = null,
  actions: @Composable () -> Unit = {},
) {
  MediumFlexibleTopAppBar(
    title = { Text(title, fontWeight = FontWeight.Bold) },
    subtitle = subtitle?.let { { Text(it) } },
    navigationIcon = {
      if (onBack != null) {
        EnergyIconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp)) {
          Icon(
            painter = painterResource(io.github.raghavsatyadev.support.R.drawable.ic_back),
            contentDescription = stringResource(R.string.navigate_back),
          )
        }
      }
    },
    actions = { actions() },
    scrollBehavior = scrollBehavior,
    colors = energyTopBarColors(),
  )
}

/**
 * The AdMob banner, kept as a View. Nothing in previews, nothing until UMP consent allows ads, and
 * nothing while a YouTube video floats in picture-in-picture. Each banner is destroyed when it
 * leaves the screen, so no hidden banner keeps requesting ads.
 */
@Composable
fun AdBanner(modifier: Modifier = Modifier) {
  if (LocalInspectionMode.current) return
  val activity = LocalContext.current as? ComponentActivity ?: return
  val canShowAds by AdConsent.canShowAds.collectAsStateWithLifecycle()
  val videoInPip by AdExtensions.videoInPip.collectAsStateWithLifecycle()
  if (!canShowAds || videoInPip) return
  // Preload one interstitial for the next action that shows one.
  LaunchedEffect(activity) { activity.loadInterstitialAd() }
  val config = LocalConfiguration.current
  // Reload the adaptive banner on orientation or width changes, since MainActivity is not
  // recreated.
  key(config.orientation, config.screenWidthDp) {
    AndroidView(
      // Opaque down to the screen edge: lists scroll under the bottom bar and would show through.
      modifier =
        modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.background)
          .navigationBarsPadding(),
      factory = { context -> FrameLayout(context).also { AdUtil.loadBannerAd(activity, it) } },
      onRelease = { frame ->
        (frame.getChildAt(0) as? AdView)?.destroy()
        frame.removeAllViews()
      },
    )
  }
}

/**
 * An icon set inside a Material shape, so each kind of thing (songs, keys, search) is told apart by
 * shape as well as colour.
 */
@Composable
fun ShapeIcon(
  painter: Painter,
  container: Color,
  content: Color,
  modifier: Modifier = Modifier,
  shape: RoundedPolygon = MaterialShapes.Cookie9Sided,
  size: Dp = 56.dp,
) {
  Box(
    modifier = modifier.size(size).clip(shape.toShape()).background(container),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      painter = painter,
      contentDescription = null,
      tint = content,
      modifier = Modifier.size(size / 2.2f),
    )
  }
}

/** A short Borealis status badge. */
@Composable
fun StatusPill(
  text: String,
  modifier: Modifier = Modifier,
  hue: EnergyHue? = null,
  filled: Boolean = false,
) {
  EnergyBadge(hue = hue, filled = filled, modifier = modifier) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun StatusPillPreview() {
  AppTheme {
    StatusPill(text = "Found", hue = EnergyHue.Emerald, filled = true)
  }
}

/** Borealis glass dropdown menu surface replacing plain Material 3 tonal popup chrome. */
@Composable
fun BorealisDropdownMenu(
  expanded: Boolean,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  DropdownMenu(
    expanded = expanded,
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    shape = RoundedCornerShape(22.dp),
    containerColor = scheme.surfaceContainerLow,
    tonalElevation = 0.dp,
    shadowElevation = 8.dp,
    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = if (dark) 0.55f else 0.75f)),
    content = content,
  )
}

/**
 * A friendly Borealis glass empty state: soft hue-tinted icon, title, hint, and optional action.
 */
@Composable
fun EmptyState(
  painter: Painter,
  title: String,
  hint: String,
  modifier: Modifier = Modifier,
  hue: EnergyHue = LocalAppEnergyHue.current,
  action: (@Composable () -> Unit)? = null,
) {
  val dark = isDarkEnergy
  Box(modifier = modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
    GlassPanel(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ShapeIcon(
          painter = painter,
          container = hue.core.copy(alpha = if (dark) 0.16f else 0.12f),
          content = if (dark) hue.darkInk else hue.ink,
          shape = MaterialShapes.SoftBurst,
          size = 84.dp,
        )
        Text(
          title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center,
        )
        Text(
          hint,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        action?.invoke()
      }
    }
  }
}
