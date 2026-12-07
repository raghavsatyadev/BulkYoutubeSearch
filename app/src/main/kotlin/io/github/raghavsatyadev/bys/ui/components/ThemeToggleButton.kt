@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.bys.ui.theme.ThemeMode
import io.github.raghavsatyadev.bys.ui.theme.rememberThemeRevealTrigger

/**
 * A top-bar sun/moon button: shows the sun in dark colours and the moon in light ones, and one tap
 * switches to the other. The new colours are uncovered by a circle growing from the button.
 */
@Composable
fun ThemeToggleButton(mode: ThemeMode, onPick: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
  val dark = mode.isDark(isSystemInDarkTheme())
  val reveal = rememberThemeRevealTrigger()
  val label =
    stringResource(if (dark) R.string.theme_switch_to_light else R.string.theme_switch_to_dark)
  IconTooltip(label) {
    IconButton(
      onClick = {
        val next = if (dark) ThemeMode.LIGHT else ThemeMode.DARK
        reveal.run(!dark) { onPick(next) }
      },
      shapes = IconButtonDefaults.shapes(),
      modifier = modifier.then(reveal.modifier),
    ) {
      Icon(
        painter = painterResource(if (dark) R.drawable.ic_light_mode else R.drawable.ic_dark_mode),
        contentDescription = label,
      )
    }
  }
}

@Preview(name = "Light", showBackground = true)
@Composable
private fun ThemeToggleButtonLightPreview() {
  AppTheme(darkTheme = false) { ThemeToggleButton(ThemeMode.LIGHT, {}) }
}

@Preview(name = "Dark", showBackground = true)
@Composable
private fun ThemeToggleButtonDarkPreview() {
  AppTheme(darkTheme = true) { ThemeToggleButton(ThemeMode.DARK, {}) }
}
