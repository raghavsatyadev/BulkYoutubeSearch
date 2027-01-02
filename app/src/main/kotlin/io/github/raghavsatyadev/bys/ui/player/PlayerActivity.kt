@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.player

import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.text.Html
import android.util.Rational
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.FullscreenListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.components.AppTopBar
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.support.Constants.Other.YOUTUBE_LINK
import io.github.raghavsatyadev.support.extensions.ads.AdExtensions
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toKotlinObject
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetail

/** Plays one found song. Its own activity, so it can shrink into picture-in-picture. */
class PlayerActivity : ComponentActivity() {
  private var inPip by mutableStateOf(false)

  /** Full screen from our button or the player's own: landscape, no system bars. */
  private var fullscreen by mutableStateOf(false)

  /** The player's own full-screen view, while its full-screen button is on. */
  private var playerFullscreenView by mutableStateOf<View?>(null)
  private var exitPlayerFullscreen: (() -> Unit)? = null

  companion object {
    private const val SONG = "SONG"

    fun intent(context: Context, songJson: String): Intent =
      Intent(context, PlayerActivity::class.java).putExtra(SONG, songJson)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    val song = intent.getStringExtra(SONG)?.toKotlinObject<SongDetail>()
    if (song == null) {
      finish()
      return
    }
    setContent { AppTheme { Box { PlayerScreen(song) } } }
  }

  private fun exitFullscreen() {
    val exit = exitPlayerFullscreen
    if (exit != null) exit() else fullscreen = false
  }

  /** Landscape without system bars while full screen; back to portrait when it ends. */
  private fun applyFullscreen(on: Boolean) {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (on) {
      requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
      controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
      requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
      controller.show(WindowInsetsCompat.Type.systemBars())
    }
  }

  @Composable
  private fun PlayerScreen(song: SongDetail) {
    var wasFullscreen by remember { mutableStateOf(false) }
    LaunchedEffect(fullscreen) {
      // Leave the orientation alone on open; only undo what full screen changed.
      if (fullscreen || wasFullscreen) applyFullscreen(fullscreen)
      wasFullscreen = fullscreen
    }
    NavigationBackHandler(
      state = rememberNavigationEventState(NavigationEventInfo.None),
      isBackEnabled = fullscreen,
      onBackCompleted = { exitFullscreen() },
    )
    val immersive = inPip || fullscreen
    val decodedTitle =
      remember(song.title) {
        Html.fromHtml(song.title, Html.FROM_HTML_MODE_COMPACT)?.toString() ?: song.title
      }
    val decodedArtist =
      remember(song.artist) {
        Html.fromHtml(song.artist, Html.FROM_HTML_MODE_COMPACT)?.toString() ?: song.artist
      }

    PlayerScreenContent(
      title = decodedTitle,
      artist = decodedArtist,
      immersive = immersive,
      fullscreen = fullscreen,
      onBack = ::finish,
      onEnterFullscreen = { fullscreen = true },
      playerContent = { frameModifier ->
        AndroidView(
          modifier = frameModifier,
          factory = { context ->
            YouTubePlayerView(context).also { view ->
              lifecycle.addObserver(view)
              view.enableAutomaticInitialization = false
              // The player's own full-screen button hands us its view to show full size.
              view.addFullscreenListener(
                object : FullscreenListener {
                  override fun onEnterFullscreen(fullscreenView: View, exitFullscreen: () -> Unit) {
                    playerFullscreenView = fullscreenView
                    exitPlayerFullscreen = exitFullscreen
                    fullscreen = true
                  }

                  override fun onExitFullscreen() {
                    playerFullscreenView = null
                    exitPlayerFullscreen = null
                    fullscreen = false
                  }
                }
              )
              view.initialize(
                object : AbstractYouTubePlayerListener() {
                  override fun onReady(youTubePlayer: YouTubePlayer) {
                    youTubePlayer.loadVideo(extractYouTubeVideoId(song.link), 0f)
                  }
                },
                IFramePlayerOptions.Builder(context).controls(1).fullscreen(1).build(),
              )
            }
          },
        )
      },
    )

    playerFullscreenView?.let { fullView ->
      AndroidView(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim),
        factory = { context -> FrameLayout(context) },
        update = { frame ->
          if (fullView.parent !== frame) {
            (fullView.parent as? ViewGroup)?.removeView(fullView)
            frame.removeAllViews()
            frame.addView(
              fullView,
              FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
              ),
            )
          }
        },
      )
    }
  }

  override fun onUserLeaveHint() {
    super.onUserLeaveHint()
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        packageManager.hasSystemFeature(
          android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE
        ) &&
        !isInPictureInPictureMode
    ) {
      runCatching {
        enterPictureInPictureMode(
          PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()
        )
      }
    }
  }

  override fun onPictureInPictureModeChanged(
    isInPictureInPictureMode: Boolean,
    newConfig: Configuration,
  ) {
    super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
    inPip = isInPictureInPictureMode
    AdExtensions.setVideoInPip(isInPictureInPictureMode)
  }

  override fun onDestroy() {
    AdExtensions.setVideoInPip(false)
    super.onDestroy()
  }
}

@Composable
fun PlayerScreenContent(
  title: String,
  artist: String,
  immersive: Boolean,
  fullscreen: Boolean,
  onBack: () -> Unit,
  onEnterFullscreen: () -> Unit,
  modifier: Modifier = Modifier,
  playerContent: @Composable (Modifier) -> Unit = { frameModifier ->
    Box(
      modifier = frameModifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_play),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(48.dp),
      )
    }
  },
) {
  val scroll = TopAppBarDefaults.pinnedScrollBehavior()
  val appHue = LocalAppEnergyHue.current
  // The player stays in the same place in the tree in and out of picture-in-picture, so the
  // video keeps playing; only the chrome around it comes and goes.
  EnergyScaffold(
    modifier = modifier,
    topBar = {
      if (!immersive) {
        AppTopBar(
          title = stringResource(R.string.now_playing),
          scrollBehavior = scroll,
          onBack = onBack,
        )
      }
    },
    // No ads on this screen: it shows an embedded YouTube player (YouTube API Services policy),
    // and it shrinks into picture-in-picture, where nothing may cover the video.
  ) { padding ->
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .then(if (fullscreen) Modifier.background(MaterialTheme.colorScheme.scrim) else Modifier)
          .padding(if (immersive) PaddingValues() else padding)
    ) {
      if (!immersive) {
        StageLight(hue = { appHue }, gain = { 0.28f })
      }
      val maxVideoHeight = maxHeight * 0.6f
      val scrollState = rememberScrollState()
      Column(
        modifier =
          if (immersive) Modifier.fillMaxSize()
          else Modifier.fillMaxSize().verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        val frameModifier =
          if (immersive) Modifier.fillMaxSize()
          else
            Modifier.align(Alignment.CenterHorizontally)
              .padding(16.dp)
              .heightIn(max = maxVideoHeight)
              .aspectRatio(16f / 9f)
              .clip(MaterialTheme.shapes.large)
        playerContent(frameModifier)
        if (!immersive) {
          EnergySecondaryButton(
            onClick = onEnterFullscreen,
            modifier = Modifier.padding(horizontal = 16.dp),
          ) {
            Icon(
              painterResource(R.drawable.ic_fullscreen),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.full_screen))
          }
          Column(
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(
              artist,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Preview(name = "Light - Portrait", showBackground = true)
@Composable
private fun PreviewPlayerScreenLight() {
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
private fun PreviewPlayerScreenDark() {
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
private fun PreviewPlayerScreenFullscreen() {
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

/**
 * Extracts the 11-character YouTube video id from watch, youtu.be, shorts, or embed URLs, stripping
 * extra query parameters like `&t=` or `&list=`.
 */
internal fun extractYouTubeVideoId(raw: String): String {
  val trimmed = raw.trim()
  if (trimmed.isEmpty()) return ""
  val patterns =
    listOf(
      Regex("""[?&]v=([A-Za-z0-9_-]{6,})"""),
      Regex("""youtu\.be/([A-Za-z0-9_-]{6,})"""),
      Regex("""/(?:shorts|embed|live)/([A-Za-z0-9_-]{6,})"""),
    )
  for (regex in patterns) {
    val match = regex.find(trimmed)
    if (match != null) return match.groupValues[1]
  }
  return trimmed.removePrefix(YOUTUBE_LINK).substringBefore('&').substringBefore('?')
}
