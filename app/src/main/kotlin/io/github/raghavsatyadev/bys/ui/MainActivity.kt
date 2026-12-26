@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler as SystemNavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState as rememberSystemNavigationEventState
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsHost
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.nav3.CONTAINER_DURATION
import io.github.raghavsatyadev.appkit.nav3.LocalSharedTransitionScope
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.appkit.updater.ui.UpdateDialog
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.components.MANAGE_KEYS_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.REVIEW_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.reviewItemContainer
import io.github.raghavsatyadev.bys.ui.dashboard.DashboardScreen
import io.github.raghavsatyadev.bys.ui.found_songs.FoundSongsScreen
import io.github.raghavsatyadev.bys.ui.manage_keys.ManageKeysScreen
import io.github.raghavsatyadev.bys.ui.onboarding.BulkResultAction
import io.github.raghavsatyadev.bys.ui.onboarding.BysOnboardingScreen
import io.github.raghavsatyadev.bys.ui.onboarding.OnboardingPrefs
import io.github.raghavsatyadev.bys.ui.onboarding.rememberOnboardingConfig
import io.github.raghavsatyadev.bys.ui.player.PlayerActivity
import io.github.raghavsatyadev.bys.ui.review.ReviewListScreen
import io.github.raghavsatyadev.bys.ui.review.ReviewPlayerScreen
import io.github.raghavsatyadev.bys.ui.review.ReviewViewModel
import io.github.raghavsatyadev.bys.ui.review.reviewedCount
import io.github.raghavsatyadev.bys.ui.search.SearchScreen
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.bys.ui.theme.ThemePrefs
import io.github.raghavsatyadev.bys.ui.theme.savedDarkTheme
import io.github.raghavsatyadev.bys.update.AppUpdatesHolder
import io.github.raghavsatyadev.support.Constants.Other.YOUTUBE_LINK
import io.github.raghavsatyadev.support.extensions.ImplicitIntentExtensions.openBrowser
import io.github.raghavsatyadev.support.extensions.ads.AdConsent
import io.github.raghavsatyadev.support.extensions.serializer.SerializationExtensions.toJsonString
import kotlinx.serialization.Serializable

@Serializable data object Dashboard : NavKey

/** [container]: the dashboard card the screen grows out of, or null. */
@Serializable data class Search(val container: String? = null) : NavKey

@Serializable data class FoundSongs(val container: String) : NavKey

@Serializable data class ManageKeys(val fromCard: Boolean = false) : NavKey

@Serializable data object ReviewList : NavKey

@Serializable data class ReviewPlayer(val key: String, val fromCard: Boolean = true) : NavKey

class MainActivity : ComponentActivity() {
  private val viewModel: AppViewModel by viewModels()
  private val reviewViewModel: ReviewViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    // Covers a choice saved before the system was told about it.
    ThemePrefs.applyNightMode(this)
    if (savedInstanceState == null) viewModel.setupData()
    // UMP consent first; ads (and the Mobile Ads SDK) start only once it allows them.
    AdConsent.gather(this)
    val updates = AppUpdatesHolder.get(this)
    if (savedInstanceState == null) updates.check(manual = false)
    setContent {
      // ExpressiveAppTheme (inside AppTheme) hosts the theme reveal and keeps the system bar
      // icons in step with the saved light/dark choice.
      AppTheme(darkTheme = savedDarkTheme()) {
        BysApp(
          viewModel = viewModel,
          reviewViewModel = reviewViewModel,
          onCheckForUpdates = { updates.check(manual = true) },
        )
        UpdateDialog(updates)
        DiagnosticsHost()
      }
    }
  }

  override fun onResume() {
    super.onResume()
    AppUpdatesHolder.attach(this)
  }
}

private const val SLIDE_MILLIS = 350

private const val FADE_IN_MILLIS = 220

private const val FADE_OUT_MILLIS = 120

private val SlideEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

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
  // Fixed-duration tweens, not springs: predictive back seeks them by duration.
  val slide = tween<IntOffset>(SLIDE_MILLIS, easing = SlideEasing)
  return (slideInHorizontally(slide) { (it * 0.3f).toInt() * dir } +
    fadeIn(tween(FADE_IN_MILLIS))) togetherWith
    (slideOutHorizontally(slide) { -(it * 0.3f).toInt() * dir } + fadeOut(tween(FADE_OUT_MILLIS)))
}

private fun popTransition(motion: MotionScheme, animate: Boolean): ContentTransform =
  if (!animate) EnterTransition.None togetherWith ExitTransition.None
  else sharedAxisX(motion, forward = false, animate = true)

private const val GROWS = "bys.containerTransform"
private const val REVIEW_PLAYER = "bys.reviewPlayer"

private val growsFromCard: Map<String, Any> = mapOf(GROWS to true)
private val reviewPlayerFromCard: Map<String, Any> = mapOf(GROWS to true, REVIEW_PLAYER to true)
private val reviewPlayerPlain: Map<String, Any> = mapOf(REVIEW_PLAYER to true)

/** True when the top screen of this scene grows out of a card. */
private fun Scene<NavKey>.grows(): Boolean = entries.lastOrNull()?.metadata?.get(GROWS) == true

/** True when the top screen of this scene is [ReviewPlayer]. */
private fun Scene<NavKey>.isReviewPlayer(): Boolean =
  entries.lastOrNull()?.metadata?.get(REVIEW_PLAYER) == true

/** How long the leaving screen takes to fade once the container transform is nearly done. */
private const val HOLD_FADE_MILLIS = 80

/**
 * Both screens hold still while a screen grows out of its card (or shrinks back into it): the
 * shared bounds carry the motion, and the screen underneath stays drawn until the end.
 *
 * The entering side keeps a real (if invisible, 0.99 → 1) fade that lasts the whole transform, so
 * the scene transition always has something to run. The leaving side fades only at the end, as in
 * JobFinder and SCUS. Under a predictive back swipe navigation3 1.3 scrubs only these fades (delays
 * ignored); the shared bounds follow the finger through sharedContainer's SeekToTarget config.
 */
private fun hold(): ContentTransform =
  fadeIn(tween(CONTAINER_DURATION), initialAlpha = 0.99f) togetherWith
    fadeOut(tween(HOLD_FADE_MILLIS, delayMillis = CONTAINER_DURATION - HOLD_FADE_MILLIS))

@Composable
private fun BysApp(
  viewModel: AppViewModel,
  reviewViewModel: ReviewViewModel,
  onCheckForUpdates: () -> Unit,
) {
  val context = LocalContext.current
  val onboardingConfig = rememberOnboardingConfig()
  val motion = MaterialTheme.motionScheme
  var replayingOnboarding by rememberSaveable { mutableStateOf(false) }

  AnimatedContent(
    targetState = onboardingConfig.hasCompleted,
    transitionSpec = {
      fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
    },
    label = "onboardingGate",
  ) { completed ->
    if (!completed) {
      // Registered outside BysOnboardingScreen so step 2+ goes back a step via AppKit, and step 1
      // during a replay returns to the dashboard instead of leaving the app.
      SystemNavigationBackHandler(
        state = rememberSystemNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = replayingOnboarding,
        onBackCompleted = {
          replayingOnboarding = false
          OnboardingPrefs.complete(
            context = context,
            separatorMode = onboardingConfig.separatorMode,
            resultAction = onboardingConfig.resultAction,
          )
        },
      )
      BysOnboardingScreen(
        viewModel = viewModel,
        onFinished = { replayingOnboarding = false },
      )
    } else {
      BysMainNavHost(
        viewModel = viewModel,
        reviewViewModel = reviewViewModel,
        defaultResultAction = onboardingConfig.resultAction,
        onReplayOnboarding = {
          replayingOnboarding = true
          OnboardingPrefs.reset(context)
        },
        onCheckForUpdates = onCheckForUpdates,
      )
    }
  }
}

@Composable
private fun BysMainNavHost(
  viewModel: AppViewModel,
  reviewViewModel: ReviewViewModel,
  defaultResultAction: BulkResultAction,
  onReplayOnboarding: () -> Unit,
  onCheckForUpdates: () -> Unit,
) {
  val backStack = rememberNavBackStack(Dashboard)
  val motion = MaterialTheme.motionScheme
  val animate = animationsEnabled()
  val reviewCardPresent by reviewViewModel.canShrinkBackToCard.collectAsStateWithLifecycle()
  val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
  // One state object for every back (edge swipe, back key, in-app button):
  // swapping it mid-gesture stops the screen following the finger.
  val pop: Scene<NavKey>.() -> ContentTransform = {
    val useContainerTransform = animate && grows() && (!isReviewPlayer() || reviewCardPresent)
    if (useContainerTransform) hold() else popTransition(motion, animate)
  }
  // Entries, scenes and the back handler live inside the layout, so the scenes share its scope.
  SharedTransitionLayout {
    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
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
                  onSearch = { backStack.add(Search(it)) },
                  onFoundSongs = { backStack.add(FoundSongs(it)) },
                  onManageKeys = { fromCard -> backStack.add(ManageKeys(fromCard = fromCard)) },
                  onReview = { backStack.add(ReviewList) },
                  reviewSummary = reviewSummary(reviewViewModel),
                  onReplayOnboarding = onReplayOnboarding,
                  onCheckForUpdates = onCheckForUpdates,
                )
              }
              entry<Search>(
                metadata = { key -> if (key.container != null) growsFromCard else emptyMap() }
              ) { key ->
                GrowingScreen(key.container) {
                  SearchScreen(
                    viewModel = viewModel,
                    onBack = back,
                    onManageKeys = { backStack.add(ManageKeys()) },
                  )
                }
              }
              entry<FoundSongs>(metadata = growsFromCard) { key ->
                GrowingScreen(key.container) {
                  FoundSongsScreen(
                    viewModel = viewModel,
                    onBack = back,
                    onPlay = { song, context ->
                      when (defaultResultAction) {
                        BulkResultAction.QUEUE_REVIEW -> {
                          val reviewKey = song.oldTitle
                          if (reviewKey.isNotBlank()) {
                            reviewViewModel.startQueue(reviewKey)
                            backStack.add(ReviewPlayer(reviewKey, fromCard = false))
                          } else {
                            context.startActivity(
                              PlayerActivity.intent(context, song.toJsonString())
                            )
                          }
                        }
                        BulkResultAction.OPEN_YOUTUBE -> {
                          if (song.link.isNotBlank()) {
                            val url =
                              if (song.link.startsWith("http")) song.link
                              else "$YOUTUBE_LINK${song.link}"
                            context.openBrowser(url)
                          } else {
                            context.startActivity(
                              PlayerActivity.intent(context, song.toJsonString())
                            )
                          }
                        }
                        BulkResultAction.IN_APP_PLAYER -> {
                          context.startActivity(PlayerActivity.intent(context, song.toJsonString()))
                        }
                      }
                    },
                  )
                }
              }
              entry<ManageKeys>(
                metadata = { key -> if (key.fromCard) growsFromCard else emptyMap() }
              ) { key ->
                GrowingScreen(MANAGE_KEYS_CONTAINER.takeIf { key.fromCard }) {
                  ManageKeysScreen(viewModel = viewModel, onBack = back)
                }
              }
              entry<ReviewList>(metadata = growsFromCard) {
                GrowingScreen(REVIEW_CONTAINER) {
                  ReviewListScreen(
                    viewModel = reviewViewModel,
                    onBack = back,
                    onOpen = { key -> backStack.add(ReviewPlayer(key)) },
                  )
                }
              }
              entry<ReviewPlayer>(
                metadata = { key -> if (key.fromCard) reviewPlayerFromCard else reviewPlayerPlain }
              ) { key ->
                // After Next or Previous the screen slides back, so it must not also shrink into
                // the card it was opened from.
                val current by reviewViewModel.currentKey.collectAsStateWithLifecycle()
                val onOpenedSong = current.isEmpty() || current == key.key
                GrowingScreen(
                  reviewItemContainer(key.key).takeIf { key.fromCard && onOpenedSong }
                ) {
                  ReviewPlayerScreen(viewModel = reviewViewModel, startKey = key.key, onBack = back)
                }
              }
            },
        )
      val sceneState =
        rememberSceneState(
          entries = decoratedEntries,
          sceneStrategies = listOf(SinglePaneSceneStrategy()),
          sharedTransitionScope = this@SharedTransitionLayout,
          onBack = back,
        )
      val backEventState = rememberNavigationEventState(sceneState)
      NavigationBackHandler(sceneState, backEventState, onBackCompleted = back)
      NavDisplay(
        sceneState = sceneState,
        navigationEventState = backEventState,
        transitionSpec = {
          if (animate && targetState.grows()) hold()
          else sharedAxisX(motion, forward = true, animate)
        },
        popTransitionSpec = { initialState.pop() },
        predictivePopTransitionSpec = { initialState.pop() },
      )
    }
  }
}

/** A screen that is wrapped whole, background included, so it can grow out of [container]. */
@Composable
private fun GrowingScreen(container: String?, content: @Composable () -> Unit) {
  val modifier =
    if (container != null) {
      // An opaque backdrop, so the screen underneath never shows through while it shrinks.
      Modifier.sharedContainer(
          container,
          fullScreen = true,
          backdrop = MaterialTheme.colorScheme.background,
        )
        .background(MaterialTheme.colorScheme.background)
    } else {
      Modifier
    }
  Box(modifier) { content() }
}

/** "12 of 650 reviewed" for the dashboard card. */
@Composable
private fun reviewSummary(reviewViewModel: ReviewViewModel): String {
  val items by reviewViewModel.items.collectAsStateWithLifecycle()
  val all = items.orEmpty()
  return stringResource(R.string.reviewed_of, all.reviewedCount(), all.size)
}
