@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.review

import android.content.Context
import android.net.Uri
import android.view.accessibility.AccessibilityManager
import androidx.annotation.OptIn as AndroidXOptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import androidx.media3.ui.compose.material3.buttons.PlayPauseButton
import androidx.media3.ui.compose.material3.indicator.DurationText
import androidx.media3.ui.compose.material3.indicator.PositionText
import androidx.media3.ui.compose.material3.indicator.ProgressSlider
import io.github.raghavsatyadev.bys.R
import kotlinx.coroutines.delay

private const val CONTROLS_TIMEOUT_MILLIS = 3_000L

/**
 * The local file, muted by default so it does not talk over the YouTube video. Its control bar
 * hides after a few seconds of playing; a tap on the video shows or hides it.
 */
@AndroidXOptIn(UnstableApi::class)
@Composable
internal fun LocalVideo(
  exo: ExoPlayer,
  uri: Uri,
  muted: Boolean,
  onToggleMute: () -> Unit,
  playing: Boolean,
  modifier: Modifier,
) {
  LaunchedEffect(uri) {
    exo.setMediaItem(MediaItem.fromUri(uri))
    exo.prepare()
    exo.playWhenReady = true
  }
  LaunchedEffect(muted) { exo.volume = if (muted) 0f else 1f }

  val context = LocalContext.current
  var touchExplorationEnabled by
    remember(context) {
      val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
      mutableStateOf(am?.isTouchExplorationEnabled == true)
    }
  DisposableEffect(context) {
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled ->
      touchExplorationEnabled = enabled
    }
    am?.addTouchExplorationStateChangeListener(listener)
    touchExplorationEnabled = am?.isTouchExplorationEnabled == true
    onDispose { am?.removeTouchExplorationStateChangeListener(listener) }
  }

  var showControls by rememberSaveable { mutableStateOf(true) }
  val sliderInteraction = remember { MutableInteractionSource() }
  val dragging by sliderInteraction.collectIsDraggedAsState()
  val pressing by sliderInteraction.collectIsPressedAsState()
  LaunchedEffect(touchExplorationEnabled) {
    if (touchExplorationEnabled) showControls = true
  }
  // Hide only while the video plays, nobody touches the seek bar, and TalkBack is off.
  LaunchedEffect(showControls, playing, dragging, pressing, touchExplorationEnabled) {
    if (showControls && playing && !dragging && !pressing && !touchExplorationEnabled) {
      delay(CONTROLS_TIMEOUT_MILLIS)
      showControls = false
    }
  }

  val toggleControlsLabel =
    stringResource(
      if (showControls) R.string.review_hide_controls else R.string.review_show_controls
    )
  Box(
    modifier =
      modifier.background(Color.Black).clickable(
        interactionSource = null,
        indication = null,
        onClickLabel = toggleControlsLabel,
      ) {
        showControls = !showControls
      }
  ) {
    // TextureView participates in Compose graphicsLayer alpha/translation (predictive back slide
    // and fadeOut after Next); SurfaceView ignores parent alpha and stays at full brightness.
    ContentFrame(
      player = exo,
      modifier = Modifier.fillMaxSize(),
      surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
      contentScale = ContentScale.Fit,
    )
    AnimatedVisibility(
      visible = showControls,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      ControlBar(exo, sliderInteraction, muted, onToggleMute)
    }
  }
}

@AndroidXOptIn(UnstableApi::class)
@Composable
private fun ControlBar(
  exo: ExoPlayer,
  sliderInteraction: MutableInteractionSource,
  muted: Boolean,
  onToggleMute: () -> Unit,
) {
  val white = Color.White
  Row(
    modifier =
      Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    PlayPauseButton(player = exo, tint = white)
    PositionText(player = exo, color = white)
    ProgressSlider(
      player = exo,
      modifier = Modifier.weight(1f),
      colors =
        SliderDefaults.colors(
          thumbColor = MaterialTheme.colorScheme.primary,
          activeTrackColor = MaterialTheme.colorScheme.primary,
          inactiveTrackColor = white.copy(alpha = 0.3f),
        ),
      interactionSource = sliderInteraction,
    )
    DurationText(player = exo, color = white)
    IconButton(onClick = onToggleMute, shapes = IconButtonDefaults.shapes()) {
      Icon(
        painterResource(if (muted) R.drawable.ic_volume_off else R.drawable.ic_volume_up),
        contentDescription =
          stringResource(if (muted) R.string.review_unmute_local else R.string.review_mute_local),
        tint = white,
      )
    }
  }
}
