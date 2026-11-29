@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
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
import io.github.raghavsatyadev.bys.ui.theme.animationsEnabled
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
    setContent { AppTheme { BysApp(viewModel, reviewViewModel) } }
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

/**
 * Edge-aware linear predictive back: NavDisplay scrubs this with the swipe progress (`0f..1f`), so
 * every part uses [LinearEasing] of equal length and fades only in the final third.
 */
private fun predictivePopTransition(swipeEdge: Int, animate: Boolean): ContentTransform {
  if (!animate) return EnterTransition.None togetherWith ExitTransition.None
  val slideDir =
    when (swipeEdge) {
      NavigationEvent.EDGE_LEFT -> 1
      NavigationEvent.EDGE_RIGHT -> -1
      else -> 0
    }
  val pivotX =
    when (swipeEdge) {
      NavigationEvent.EDGE_LEFT -> 0.75f
      NavigationEvent.EDGE_RIGHT -> 0.25f
      else -> 0.5f
    }
  val linearFloat = tween<Float>(PREDICTIVE_BACK_MS, easing = LinearEasing)
  val linearOffset = tween<IntOffset>(PREDICTIVE_BACK_MS, easing = LinearEasing)
  val enter =
    scaleIn(linearFloat, initialScale = 0.94f) +
      slideInHorizontally(linearOffset) { -slideDir * (it / 12) } +
      fadeIn(linearFloat, initialAlpha = 0.85f)
  val exit =
    scaleOut(linearFloat, targetScale = 0.88f, transformOrigin = TransformOrigin(pivotX, 0.5f)) +
      slideOutHorizontally(linearOffset) { slideDir * (it / 8) } +
      fadeOut(
        tween(
          durationMillis = PREDICTIVE_BACK_MS / 3,
          delayMillis = PREDICTIVE_BACK_MS * 2 / 3,
          easing = LinearEasing,
        )
      )
  return enter togetherWith exit
}

private const val PREDICTIVE_BACK_MS = 300

@Composable
private fun BysApp(viewModel: AppViewModel, reviewViewModel: ReviewViewModel) {
  val backStack = rememberNavBackStack(Dashboard)
  val motion = MaterialTheme.motionScheme
  val animate = animationsEnabled()
  val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
  NavDisplay(
    backStack = backStack,
    onBack = back,
    entryDecorators =
      listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
      ),
    transitionSpec = { sharedAxisX(motion, forward = true, animate) },
    popTransitionSpec = { sharedAxisX(motion, forward = false, animate) },
    predictivePopTransitionSpec = { swipeEdge -> predictivePopTransition(swipeEdge, animate) },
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
}

/** "12 of 650 reviewed" for the dashboard card. */
@Composable
private fun reviewSummary(reviewViewModel: ReviewViewModel): String {
  val items by reviewViewModel.items.collectAsStateWithLifecycle()
  val all = items.orEmpty()
  return stringResource(R.string.reviewed_of, all.reviewedCount(), all.size)
}
