package io.github.raghavsatyadev.bys.ui.player

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.bys.ui.theme.AppTheme

@Preview(name = "Light - Portrait", showBackground = true)
@Composable
fun PlayerScreenLightPreview() {
  AppTheme {
    PlayerScreenContent(
      title = "Midnight City (Official Video)",
      artist = "M83",
      immersive = false,
      fullscreen = false,
      onBack = {},
      onEnterFullscreen = {},
    )
  }
}

@Preview(
  name = "Dark - Portrait",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun PlayerScreenDarkPreview() {
  AppTheme {
    PlayerScreenContent(
      title = "Runaway",
      artist = "AURORA",
      immersive = false,
      fullscreen = false,
      onBack = {},
      onEnterFullscreen = {},
    )
  }
}

@Preview(name = "Fullscreen", showBackground = true)
@Composable
fun PlayerScreenFullscreenPreview() {
  AppTheme {
    PlayerScreenContent(
      title = "Midnight City (Official Video)",
      artist = "M83",
      immersive = true,
      fullscreen = true,
      onBack = {},
      onEnterFullscreen = {},
    )
  }
}
