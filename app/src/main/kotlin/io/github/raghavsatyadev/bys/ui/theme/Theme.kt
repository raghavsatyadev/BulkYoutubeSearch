package io.github.raghavsatyadev.bys.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveAppTheme
import io.github.raghavsatyadev.support.R

/**
 * The colour roles come from the Material Theme Builder export in the support module
 * (`md_theme_*`), so the Compose screens and any remaining Views share one palette. They are read
 * through resources forced to [darkTheme]'s night mode, so the saved light/dark choice wins over
 * the phone's; [darkTheme] also picks the scheme's defaults for roles the export does not cover.
 */
@Composable
private fun appColorScheme(darkTheme: Boolean): ColorScheme {
  val context = LocalContext.current
  val configuration = LocalConfiguration.current
  val res =
    remember(context, configuration, darkTheme) {
      val night = if (darkTheme) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
      val forced = Configuration(configuration)
      forced.uiMode = (forced.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
      context.createConfigurationContext(forced).resources
    }
  fun colorResource(id: Int) = Color(res.getColor(id, null))
  val base = if (darkTheme) darkColorScheme() else lightColorScheme()
  return base.copy(
    primary = colorResource(R.color.md_theme_primary),
    onPrimary = colorResource(R.color.md_theme_onPrimary),
    primaryContainer = colorResource(R.color.md_theme_primaryContainer),
    onPrimaryContainer = colorResource(R.color.md_theme_onPrimaryContainer),
    secondary = colorResource(R.color.md_theme_secondary),
    onSecondary = colorResource(R.color.md_theme_onSecondary),
    secondaryContainer = colorResource(R.color.md_theme_secondaryContainer),
    onSecondaryContainer = colorResource(R.color.md_theme_onSecondaryContainer),
    tertiary = colorResource(R.color.md_theme_tertiary),
    onTertiary = colorResource(R.color.md_theme_onTertiary),
    tertiaryContainer = colorResource(R.color.md_theme_tertiaryContainer),
    onTertiaryContainer = colorResource(R.color.md_theme_onTertiaryContainer),
    error = colorResource(R.color.md_theme_error),
    onError = colorResource(R.color.md_theme_onError),
    errorContainer = colorResource(R.color.md_theme_errorContainer),
    onErrorContainer = colorResource(R.color.md_theme_onErrorContainer),
    background = colorResource(R.color.md_theme_background),
    onBackground = colorResource(R.color.md_theme_onBackground),
    surface = colorResource(R.color.md_theme_surface),
    onSurface = colorResource(R.color.md_theme_onSurface),
    surfaceVariant = colorResource(R.color.md_theme_surfaceVariant),
    onSurfaceVariant = colorResource(R.color.md_theme_onSurfaceVariant),
    outline = colorResource(R.color.md_theme_outline),
    outlineVariant = colorResource(R.color.md_theme_outlineVariant),
    scrim = colorResource(R.color.md_theme_scrim),
    inverseSurface = colorResource(R.color.md_theme_inverseSurface),
    inverseOnSurface = colorResource(R.color.md_theme_inverseOnSurface),
    inversePrimary = colorResource(R.color.md_theme_inversePrimary),
    surfaceDim = colorResource(R.color.md_theme_surfaceDim),
    surfaceBright = colorResource(R.color.md_theme_surfaceBright),
    surfaceContainerLowest = colorResource(R.color.md_theme_surfaceContainerLowest),
    surfaceContainerLow = colorResource(R.color.md_theme_surfaceContainerLow),
    surfaceContainer = colorResource(R.color.md_theme_surfaceContainer),
    surfaceContainerHigh = colorResource(R.color.md_theme_surfaceContainerHigh),
    surfaceContainerHighest = colorResource(R.color.md_theme_surfaceContainerHighest),
  )
}

private val appShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

/**
 * AppKit's expressive theme (Google Sans Flex typography, expressive motion, system bars and the
 * circular theme reveal) over the brand colours from the support module.
 */
@Composable
fun AppTheme(darkTheme: Boolean = savedDarkTheme(), content: @Composable () -> Unit) {
  ExpressiveAppTheme(
    mode = AppThemeMode.of(darkTheme),
    colorScheme = appColorScheme(darkTheme),
    shapes = appShapes,
    content = content,
  )
}
