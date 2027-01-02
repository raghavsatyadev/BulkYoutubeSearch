@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler as SystemNavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState as rememberSystemNavigationEventState
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsHost
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.nav.AppNavTransitions
import io.github.raghavsatyadev.appkit.nav.LocalSharedTransitionScope
import io.github.raghavsatyadev.appkit.nav.ProvideNavVisibility
import io.github.raghavsatyadev.appkit.nav.sharedContainer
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

@Serializable data object Dashboard

/** [container]: the dashboard card the screen grows out of, or null. */
@Serializable data class Search(val container: String? = null)

@Serializable data class FoundSongs(val container: String)

@Serializable data class ManageKeys(val fromCard: Boolean = false)

@Serializable data object ReviewList

@Serializable data class ReviewPlayer(val key: String, val fromCard: Boolean = true)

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

/** True when [this] destination opens via a card-to-screen container transform. */
private fun NavBackStackEntry.growsFromCard(): Boolean =
  when {
    destination.hasRoute<FoundSongs>() || destination.hasRoute<ReviewList>() -> true
    destination.hasRoute<Search>() -> toRoute<Search>().container != null
    destination.hasRoute<ManageKeys>() -> toRoute<ManageKeys>().fromCard
    destination.hasRoute<ReviewPlayer>() -> toRoute<ReviewPlayer>().fromCard
    else -> false
  }

/** True when [this] destination shrinks back into its card on pop / predictive back. */
private fun NavBackStackEntry.shrinksToCard(reviewCardPresent: Boolean): Boolean =
  growsFromCard() && (!destination.hasRoute<ReviewPlayer>() || reviewCardPresent)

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
  val navController = rememberNavController()
  val animate = animationsEnabled()
  val reviewCardPresent by reviewViewModel.canShrinkBackToCard.collectAsStateWithLifecycle()
  val back: () -> Unit = {
    if (
      navController.previousBackStackEntry != null &&
        navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED
    ) {
      navController.popBackStack()
    }
  }

  SharedTransitionLayout {
    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
      NavHost(
        navController = navController,
        startDestination = Dashboard,
        enterTransition = {
          if (targetState.growsFromCard()) AppNavTransitions.containerEnter(animate)
          else AppNavTransitions.pushEnter(animate)
        },
        exitTransition = {
          if (targetState.growsFromCard()) AppNavTransitions.containerExit(enabled = animate)
          else AppNavTransitions.pushExit(animate)
        },
        popEnterTransition = {
          if (initialState.shrinksToCard(reviewCardPresent)) {
            AppNavTransitions.containerPopEnter(animate)
          } else {
            AppNavTransitions.popEnter(animate)
          }
        },
        popExitTransition = {
          if (initialState.shrinksToCard(reviewCardPresent)) {
            AppNavTransitions.containerPopExit(enabled = animate)
          } else {
            AppNavTransitions.popExit(animate)
          }
        },
        predictivePopEnterTransition = {
          if (initialState.shrinksToCard(reviewCardPresent)) {
            AppNavTransitions.containerPopEnter(animate)
          } else {
            AppNavTransitions.predictivePopEnter(animate)
          }
        },
        predictivePopExitTransition = {
          if (initialState.shrinksToCard(reviewCardPresent)) {
            AppNavTransitions.containerPopExit(enabled = animate)
          } else {
            AppNavTransitions.predictivePopExit(animate)
          }
        },
      ) {
        composable<Dashboard> {
          ProvideNavVisibility(this) {
            DashboardScreen(
              viewModel = viewModel,
              onSearch = { navController.navigate(Search(it)) },
              onFoundSongs = { navController.navigate(FoundSongs(it)) },
              onManageKeys = { fromCard ->
                navController.navigate(ManageKeys(fromCard = fromCard))
              },
              onReview = { navController.navigate(ReviewList) },
              reviewSummary = reviewSummary(reviewViewModel),
              onReplayOnboarding = onReplayOnboarding,
              onCheckForUpdates = onCheckForUpdates,
            )
          }
        }
        composable<Search> { entry ->
          val route = entry.toRoute<Search>()
          ProvideNavVisibility(this) {
            GrowingScreen(route.container) {
              SearchScreen(
                viewModel = viewModel,
                onBack = back,
                onManageKeys = { navController.navigate(ManageKeys()) },
              )
            }
          }
        }
        composable<FoundSongs> { entry ->
          val route = entry.toRoute<FoundSongs>()
          ProvideNavVisibility(this) {
            GrowingScreen(route.container) {
              FoundSongsScreen(
                viewModel = viewModel,
                onBack = back,
                onPlay = { song, context ->
                  when (defaultResultAction) {
                    BulkResultAction.QUEUE_REVIEW -> {
                      val reviewKey = song.oldTitle
                      if (reviewKey.isNotBlank()) {
                        reviewViewModel.startQueue(reviewKey)
                        navController.navigate(ReviewPlayer(reviewKey, fromCard = false))
                      } else {
                        context.startActivity(PlayerActivity.intent(context, song.toJsonString()))
                      }
                    }
                    BulkResultAction.OPEN_YOUTUBE -> {
                      if (song.link.isNotBlank()) {
                        val url =
                          if (song.link.startsWith("http")) song.link
                          else "$YOUTUBE_LINK${song.link}"
                        context.openBrowser(url)
                      } else {
                        context.startActivity(PlayerActivity.intent(context, song.toJsonString()))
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
        }
        composable<ManageKeys> { entry ->
          val route = entry.toRoute<ManageKeys>()
          ProvideNavVisibility(this) {
            GrowingScreen(MANAGE_KEYS_CONTAINER.takeIf { route.fromCard }) {
              ManageKeysScreen(viewModel = viewModel, onBack = back)
            }
          }
        }
        composable<ReviewList> {
          ProvideNavVisibility(this) {
            GrowingScreen(REVIEW_CONTAINER) {
              ReviewListScreen(
                viewModel = reviewViewModel,
                onBack = back,
                onOpen = { key -> navController.navigate(ReviewPlayer(key)) },
              )
            }
          }
        }
        composable<ReviewPlayer> { entry ->
          val route = entry.toRoute<ReviewPlayer>()
          ProvideNavVisibility(this) {
            // After Next or Previous the screen slides back, so it must not also shrink into
            // the card it was opened from.
            val current by reviewViewModel.currentKey.collectAsStateWithLifecycle()
            val onOpenedSong = current.isEmpty() || current == route.key
            GrowingScreen(
              reviewItemContainer(route.key).takeIf { route.fromCard && onOpenedSong }
            ) {
              ReviewPlayerScreen(viewModel = reviewViewModel, startKey = route.key, onBack = back)
            }
          }
        }
      }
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
