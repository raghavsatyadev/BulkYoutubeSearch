package io.github.raghavsatyadev.bys.ui.dashboard

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.bys.ui.theme.ThemeMode
import io.github.raghavsatyadev.bys.ui.theme.rememberThemeRevealTrigger

private val ThemeMode.label: Int
  get() =
    when (this) {
      ThemeMode.SYSTEM -> R.string.theme_system
      ThemeMode.LIGHT -> R.string.theme_light
      ThemeMode.DARK -> R.string.theme_dark
    }

/**
 * "Theme" on the dashboard: follow phone, light or dark. A pick that changes the colours uncovers
 * them with a circle from the picked button.
 */
@Composable
fun ThemeStrip(selected: ThemeMode, onPick: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
  val systemDark = isSystemInDarkTheme()
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLarge,
    color = MaterialTheme.colorScheme.surfaceContainer,
  ) {
    Column(Modifier.padding(16.dp)) {
      Text(
        stringResource(R.string.theme_title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(bottom = 12.dp).semantics { heading() },
      )
      SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ThemeMode.entries.forEachIndexed { index, mode ->
          val reveal = rememberThemeRevealTrigger()
          SegmentedButton(
            selected = mode == selected,
            onClick = {
              if (mode != selected) reveal.run(mode.isDark(systemDark)) { onPick(mode) }
            },
            shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
            modifier = reveal.modifier,
          ) {
            Text(
              stringResource(mode.label),
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Preview(name = "Light")
@Composable
private fun ThemeStripLightPreview() {
  AppTheme(darkTheme = false) {
    var mode by remember { mutableStateOf(ThemeMode.LIGHT) }
    ThemeStrip(mode, { mode = it })
  }
}

@Preview(name = "Dark")
@Composable
private fun ThemeStripDarkPreview() {
  AppTheme(darkTheme = true) {
    var mode by remember { mutableStateOf(ThemeMode.DARK) }
    ThemeStrip(mode, { mode = it })
  }
}
