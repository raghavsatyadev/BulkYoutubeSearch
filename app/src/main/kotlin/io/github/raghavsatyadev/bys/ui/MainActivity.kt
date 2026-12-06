@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.dashboard.DashboardScreen
import io.github.raghavsatyadev.bys.ui.found_songs.FoundSongsScreen
import io.github.raghavsatyadev.bys.ui.manage_keys.ManageKeysScreen
import io.github.raghavsatyadev.bys.ui.player.PlayerActivity
import io.github.raghavsatyadev.bys.ui.review.ReviewListScreen
import io.github.raghavsatyadev.bys.ui.review.ReviewPlayerScreen
import io.github.raghavsatyadev.bys.ui.review.ReviewViewModel
import io.github.raghavsatyadev.bys.ui.review.reviewedCount
import io.github.raghavsatyadev.bys.ui.search.SearchScreen
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.bys.ui.theme.ThemeRevealHost
import io.github.raghavsatyadev.bys.ui.theme.animationsEnabled
import io.github.raghavsatyadev.bys.ui.theme.savedDarkTheme
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toJsonString
import kotlinx.serialization.Serializable

@Serializable data object Dashboard : NavKey

@Serializable data object Search : NavKey

@Serializable data object FoundSongs : NavKey

@Serializable data object ManageKeys : NavKey

@Serializable data object ReviewList : NavKey

@Serializable data class ReviewPlayer(val key: String) : NavKey

class MainActivity : ComponentActivity() {
  private val viewModel: AppViewModel by viewModels()
  private val reviewViewModel: ReviewViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    if (savedInstanceState == null) viewModel.setupData()
    setContent {
      val dark = savedDarkTheme()
      // Status and navigation bar icons follow the saved light/dark choice.
      LaunchedEffect(dark) {
        val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
      }
      ThemeRevealHost(themeKey = dark) {
        AppTheme(darkTheme = dark) { BysApp(viewModel, reviewViewModel) }
      }
    }
  }
}

/**
 * Peer screens slide on the shared X axis: forward enters from the right, back retraces it to the
 * right, so predictive back shows the true reversal. With motion off the screens only fade.
 */
private fun sharedAxisX(
  motion: MotionScheme,
  forward: Boolean,
  animate: Boolean,
): ContentTransform {
  if (!animate)
    return fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
  val dir = if (forward) 1 else -1
  return (slideInHorizontally(motion.defaultSpatialSpec()) { (it * 0.3f).toInt() * dir } +
    fadeIn(motion.defaultEffectsSpec())) togetherWith
    (slideOutHorizontally(motion.defaultSpatialSpec()) { -(it * 0.3f).toInt() * dir } +
      fadeOut(motion.fastEffectsSpec()))
}

private fun popTransition(motion: MotionScheme, animate: Boolean): ContentTransform =
  if (!animate) EnterTransition.None togetherWith ExitTransition.None
  else sharedAxisX(motion, forward = false, animate = true)

@Composable
private fun BysApp(viewModel: AppViewModel, reviewViewModel: ReviewViewModel) {
  val backStack = rememberNavBackStack(Dashboard)
  val motion = MaterialTheme.motionScheme
  val animate = animationsEnabled()
  val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
  val decoratedEntries =
    rememberDecoratedNavEntries(
      backStack = backStack,
      entryDecorators =
        listOf(
          rememberSaveableStateHolderNavEntryDecorator(),
          rememberViewModelStoreNavEntryDecorator(),
        ),
      entryProvider =
        entryProvider {
          entry<Dashboard> {
            DashboardScreen(
              viewModel = viewModel,
              onSearch = { backStack.add(Search) },
              onFoundSongs = { backStack.add(FoundSongs) },
              onManageKeys = { backStack.add(ManageKeys) },
              onReview = { backStack.add(ReviewList) },
              reviewSummary = reviewSummary(reviewViewModel),
            )
          }
          entry<Search> {
            SearchScreen(
              viewModel = viewModel,
              onBack = back,
              onManageKeys = { backStack.add(ManageKeys) },
            )
          }
          entry<FoundSongs> {
            FoundSongsScreen(
              viewModel = viewModel,
              onBack = back,
              onPlay = { song, context ->
                context.startActivity(PlayerActivity.intent(context, song.toJsonString()))
              },
            )
          }
          entry<ManageKeys> { ManageKeysScreen(viewModel = viewModel, onBack = back) }
          entry<ReviewList> {
            ReviewListScreen(
              viewModel = reviewViewModel,
              onBack = back,
              onOpen = { key -> backStack.add(ReviewPlayer(key)) },
            )
          }
          entry<ReviewPlayer> { key ->
            ReviewPlayerScreen(viewModel = reviewViewModel, startKey = key.key, onBack = back)
          }
        },
    )
  val sceneState =
    rememberSceneState(
      entries = decoratedEntries,
      sceneStrategies = listOf(SinglePaneSceneStrategy()),
      onBack = back,
    )
  val backEventState = rememberNavigationEventState(sceneState)
  NavigationBackHandler(sceneState, backEventState, onBackCompleted = back)
  // One state object for every back (edge swipe, back key, in-app button):
  // swapping it mid-gesture stops the screen following the finger.
  NavDisplay(
    sceneState = sceneState,
    navigationEventState = backEventState,
    transitionSpec = { sharedAxisX(motion, forward = true, animate) },
    popTransitionSpec = { popTransition(motion, animate) },
    predictivePopTransitionSpec = { popTransition(motion, animate) },
  )
}

/** "12 of 650 reviewed" for the dashboard card. */
@Composable
private fun reviewSummary(reviewViewModel: ReviewViewModel): String {
  val items by reviewViewModel.items.collectAsStateWithLifecycle()
  val all = items.orEmpty()
  return stringResource(R.string.reviewed_of, all.reviewedCount(), all.size)
}
