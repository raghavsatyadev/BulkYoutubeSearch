@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalTextApi::class)

package io.github.raghavsatyadev.bys.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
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

/** Tabular figures, so song and API-key counts never shift sideways. */
private const val TABULAR = "tnum"

private fun googleSansFlexFamily(
  opsz: Float,
  rond: Float,
  wdth: Float,
  grade: Int,
): FontFamily {
  val weights =
    listOf(
      FontWeight.Light,
      FontWeight.Normal,
      FontWeight.Medium,
      FontWeight.SemiBold,
      FontWeight.Bold,
    )
  return FontFamily(
    weights.flatMap { weight ->
      listOf(
        Font(
          resId = R.font.gflex_variable,
          weight = weight,
          style = FontStyle.Normal,
          variationSettings =
            FontVariation.Settings(
              FontVariation.weight(weight.weight),
              FontVariation.width(wdth),
              FontVariation.grade(grade),
              FontVariation.Setting("opsz", opsz),
              FontVariation.Setting("ROND", rond),
            ),
        ),
        Font(
          resId = R.font.gflex_variable,
          weight = weight,
          style = FontStyle.Italic,
          variationSettings =
            FontVariation.Settings(
              FontVariation.weight(weight.weight),
              FontVariation.width(wdth),
              FontVariation.grade(grade),
              FontVariation.slant(-10f),
              FontVariation.Setting("opsz", opsz),
              FontVariation.Setting("ROND", rond),
            ),
        ),
      )
    }
  )
}

private fun TextStyle.flex(
  family: FontFamily,
  weight: FontWeight? = null,
  tabular: Boolean = false,
  trackingEm: Float? = null,
): TextStyle =
  copy(
    fontFamily = family,
    fontWeight = weight ?: fontWeight,
    letterSpacing = if (trackingEm != null) trackingEm.em else letterSpacing,
    fontFeatureSettings = if (tabular) TABULAR else fontFeatureSettings,
  )

private fun buildAppTypography(darkTheme: Boolean): Typography {
  val grade = if (darkTheme) -25 else 0
  val displayFamily = googleSansFlexFamily(opsz = 96f, rond = 60f, wdth = 106f, grade = grade)
  val headlineFamily = googleSansFlexFamily(opsz = 48f, rond = 60f, wdth = 106f, grade = grade)
  val bodyFamily = googleSansFlexFamily(opsz = 16f, rond = 15f, wdth = 100f, grade = grade)

  return Typography().let {
    Typography(
      displayLarge =
        it.displayLarge.flex(displayFamily, FontWeight.Bold, tabular = true, trackingEm = -0.025f),
      displayMedium =
        it.displayMedium.flex(displayFamily, FontWeight.Bold, tabular = true, trackingEm = -0.02f),
      displaySmall =
        it.displaySmall.flex(displayFamily, FontWeight.Bold, tabular = true, trackingEm = -0.015f),
      headlineLarge =
        it.headlineLarge.flex(headlineFamily, FontWeight.Bold, tabular = true, trackingEm = -0.02f),
      headlineMedium = it.headlineMedium.flex(headlineFamily, FontWeight.Bold, tabular = true),
      headlineSmall = it.headlineSmall.flex(headlineFamily, FontWeight.SemiBold, tabular = true),
      titleLarge = it.titleLarge.flex(headlineFamily, FontWeight.SemiBold, tabular = true),
      titleMedium = it.titleMedium.flex(bodyFamily, FontWeight.SemiBold, tabular = true),
      titleSmall = it.titleSmall.flex(bodyFamily, FontWeight.SemiBold, tabular = true),
      bodyLarge = it.bodyLarge.flex(bodyFamily),
      bodyMedium = it.bodyMedium.flex(bodyFamily, tabular = true),
      bodySmall = it.bodySmall.flex(bodyFamily),
      labelLarge = it.labelLarge.flex(bodyFamily, FontWeight.SemiBold, tabular = true),
      labelMedium = it.labelMedium.flex(bodyFamily, FontWeight.Medium, tabular = true),
      labelSmall = it.labelSmall.flex(bodyFamily, FontWeight.Medium, tabular = true),
    )
  }
}

private val appShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun AppTheme(darkTheme: Boolean = savedDarkTheme(), content: @Composable () -> Unit) {
  val typography = remember(darkTheme) { buildAppTypography(darkTheme) }
  MaterialExpressiveTheme(
    colorScheme = appColorScheme(darkTheme),
    typography = typography,
    shapes = appShapes,
    motionScheme = MotionScheme.expressive(),
    content = content,
  )
}
