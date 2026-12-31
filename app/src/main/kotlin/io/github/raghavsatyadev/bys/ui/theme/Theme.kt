package io.github.raghavsatyadev.bys.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.energyDarkColorScheme
import io.github.raghavsatyadev.appkit.energy.energyLightColorScheme
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveAppTheme

private val BysHue = EnergyHue.Coral

private val BysDarkScheme =
  energyDarkColorScheme(
    hue = BysHue,
    secondary = EnergyHue.Emerald,
    tertiary = EnergyHue.Gold,
  )

private val BysLightScheme =
  energyLightColorScheme(
    hue = BysHue,
    secondary = EnergyHue.Emerald,
    tertiary = EnergyHue.Gold,
  )

private val appShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

/**
 * Google AI-Era Borealis theme for BulkYoutubeSearch: pure `#000000`/`#FFFFFF` stage with Coral
 * signature hue, Emerald found/match accents, Gold queue/key accents, Google Sans Flex typography,
 * and circular theme reveal.
 */
@Composable
fun AppTheme(darkTheme: Boolean = savedDarkTheme(), content: @Composable () -> Unit) {
  CompositionLocalProvider(LocalAppEnergyHue provides BysHue) {
    ExpressiveAppTheme(
      mode = AppThemeMode.of(darkTheme),
      colorScheme = if (darkTheme) BysDarkScheme else BysLightScheme,
      shapes = appShapes,
      content = content,
    )
  }
}
