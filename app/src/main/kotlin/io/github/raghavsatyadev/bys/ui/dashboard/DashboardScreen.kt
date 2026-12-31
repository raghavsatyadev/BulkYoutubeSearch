@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.dashboard

import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.EnergyThemeToggleButton
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.motion.ENTRANCE_DURATION_MILLIS
import io.github.raghavsatyadev.appkit.motion.FlyToTargetHost
import io.github.raghavsatyadev.appkit.motion.StaggeredEntrance
import io.github.raghavsatyadev.appkit.motion.staggerDelayMillis
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.bys.BuildConfig
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.AppViewModel
import io.github.raghavsatyadev.bys.ui.components.AdBanner
import io.github.raghavsatyadev.bys.ui.components.AppTopBar
import io.github.raghavsatyadev.bys.ui.components.FOUND_HERO_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.IMPORT_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.REMAINING_CONTAINER
import io.github.raghavsatyadev.bys.ui.onboarding.BulkResultAction
import io.github.raghavsatyadev.bys.ui.onboarding.BulkSeparatorMode
import io.github.raghavsatyadev.bys.ui.onboarding.OnboardingPrefs
import io.github.raghavsatyadev.bys.ui.onboarding.rememberOnboardingConfig
import io.github.raghavsatyadev.bys.ui.search.searchStopReasonText
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.bys.ui.theme.ThemePrefs
import io.github.raghavsatyadev.bys.ui.theme.savedThemeMode
import io.github.raghavsatyadev.support.Constants.Other.PRIVACY_POLICY_URL
import io.github.raghavsatyadev.support.Constants.Other.YOUTUBE_TERMS_URL
import io.github.raghavsatyadev.support.extensions.ImplicitIntentExtensions.openBrowser
import io.github.raghavsatyadev.support.extensions.ads.AdConsent
import io.github.raghavsatyadev.support.work_manager.SearchStopReason
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
  viewModel: AppViewModel,
  onSearch: (container: String) -> Unit,
  onFoundSongs: (container: String) -> Unit,
  onManageKeys: (fromCard: Boolean) -> Unit,
  onReview: () -> Unit,
  reviewSummary: String,
  onReplayOnboarding: () -> Unit = {},
  onCheckForUpdates: () -> Unit = {},
) {
  val found by viewModel.foundCount.collectAsStateWithLifecycle()
  val remaining by viewModel.remainingCount.collectAsStateWithLifecycle()
  val stopped by viewModel.stoppedCount.collectAsStateWithLifecycle()
  val stopReason by viewModel.searchStopReason.collectAsStateWithLifecycle()
  val keys by viewModel.keys.collectAsStateWithLifecycle()
  val oneTime by viewModel.oneTimeRunning.collectAsStateWithLifecycle()
  val periodic by viewModel.periodicRunning.collectAsStateWithLifecycle()
  val bulkQueries by viewModel.bulkQueries.collectAsStateWithLifecycle()
  val bulkDraft = viewModel.bulkDraft
  val context = LocalContext.current
  val theme = savedThemeMode()
  val onboardingConfig = rememberOnboardingConfig()
  val privacyOptionsRequired by AdConsent.privacyOptionsRequired.collectAsStateWithLifecycle()

  // Time to full display: the dashboard is ready once its first data (the saved keys) has arrived.
  ReportDrawnWhen { keys != null }

  // Move starter songs into the ViewModel (backed by SavedStateHandle) before consuming prefs.
  LaunchedEffect(onboardingConfig.pendingStarterQueries) {
    if (onboardingConfig.pendingStarterQueries.isNotEmpty()) {
      viewModel.absorbInitialBulkQueries(onboardingConfig.pendingStarterQueries)
      OnboardingPrefs.consumeStarterQueries(context)
    }
  }

  // The tiles cascade in on the first open only, never on the way back.
  var entranceDone by rememberSaveable { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    delay((ENTRANCE_DURATION_MILLIS + staggerDelayMillis(3)).toLong())
    entranceDone = true
  }

  DashboardScreenContent(
    foundCount = found,
    remainingCount = remaining,
    stoppedCount = stopped,
    stopReason = stopReason,
    keysCount = keys?.size ?: 0,
    searching = oneTime || periodic,
    reviewSummary = reviewSummary,
    separatorMode = onboardingConfig.separatorMode,
    bulkQueries = bulkQueries,
    bulkDraft = bulkDraft,
    onBulkQueriesChange = viewModel::updateBulkQueries,
    onBulkAddQueries = viewModel::addBulkQueries,
    onBulkDraftChange = viewModel::updateBulkDraft,
    onCycleSeparatorMode = {
      OnboardingPrefs.updateSeparatorMode(context, onboardingConfig.separatorMode.next())
    },
    onSearch = onSearch,
    onQueueQueries = viewModel::queueBulkQueries,
    onFoundSongs = onFoundSongs,
    onManageKeys = onManageKeys,
    onReview = onReview,
    playEntrance = !entranceDone,
    themeMode = theme,
    onThemeMode = { ThemePrefs.set(context, it) },
    resultAction = onboardingConfig.resultAction,
    onResultAction = { OnboardingPrefs.updateResultAction(context, it) },
    onReplayOnboarding = onReplayOnboarding,
    privacyOptionsRequired = privacyOptionsRequired,
    onPrivacyPolicy = { context.openBrowser(PRIVACY_POLICY_URL) },
    onYoutubeTerms = { context.openBrowser(YOUTUBE_TERMS_URL) },
    onPrivacyOptions = { (context as? Activity)?.let { AdConsent.showPrivacyOptions(it) } },
    showCheckForUpdates = BuildConfig.SELF_UPDATE_ENABLED,
    onCheckForUpdates = onCheckForUpdates,
  )
}

@Composable
fun DashboardScreenContent(
  foundCount: Long,
  remainingCount: Long,
  keysCount: Int,
  searching: Boolean,
  reviewSummary: String,
  onSearch: (container: String) -> Unit,
  onQueueQueries: (List<String>) -> Unit = {},
  onFoundSongs: (container: String) -> Unit,
  onManageKeys: (fromCard: Boolean) -> Unit,
  onReview: () -> Unit,
  modifier: Modifier = Modifier,
  stoppedCount: Long = 0L,
  stopReason: SearchStopReason? = null,
  separatorMode: BulkSeparatorMode = BulkSeparatorMode.SMART,
  bulkQueries: List<String> = emptyList(),
  bulkDraft: String = "",
  onBulkQueriesChange: (List<String>) -> Unit = {},
  onBulkAddQueries: (List<String>) -> Unit = {
    onBulkQueriesChange((bulkQueries + it).distinct())
  },
  onBulkDraftChange: (String) -> Unit = {},
  onCycleSeparatorMode: () -> Unit = {},
  playEntrance: Boolean = false,
  themeMode: AppThemeMode = AppThemeMode.DARK,
  onThemeMode: (AppThemeMode) -> Unit = {},
  resultAction: BulkResultAction = BulkResultAction.IN_APP_PLAYER,
  onResultAction: (BulkResultAction) -> Unit = {},
  onReplayOnboarding: () -> Unit = {},
  privacyOptionsRequired: Boolean = false,
  onPrivacyPolicy: () -> Unit = {},
  onYoutubeTerms: () -> Unit = {},
  onPrivacyOptions: () -> Unit = {},
  showCheckForUpdates: Boolean = false,
  onCheckForUpdates: () -> Unit = {},
) {
  val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  val appHue = LocalAppEnergyHue.current

  // Found videos fly from the queue tile to the Found tile; the host draws them above everything.
  FlyToTargetHost(modifier = modifier) {
    EnergyScaffold(
      modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
      topBar = {
        AppTopBar(
          title = stringResource(R.string.app_title),
          subtitle = stringResource(R.string.app_subtitle),
          scrollBehavior = scroll,
          actions = {
            EnergyThemeToggleButton(
              mode = themeMode,
              onModeChange = onThemeMode,
              toLightLabel = stringResource(R.string.theme_switch_to_light),
              toDarkLabel = stringResource(R.string.theme_switch_to_dark),
              modifier = Modifier.padding(end = 6.dp),
            )
            PrivacyMenu(
              themeMode = themeMode,
              onThemeMode = onThemeMode,
              resultAction = resultAction,
              onResultAction = onResultAction,
              onReplayOnboarding = onReplayOnboarding,
              privacyOptionsRequired = privacyOptionsRequired,
              onPrivacyPolicy = onPrivacyPolicy,
              onYoutubeTerms = onYoutubeTerms,
              onPrivacyOptions = onPrivacyOptions,
              showCheckForUpdates = showCheckForUpdates,
              onCheckForUpdates = onCheckForUpdates,
              modifier = Modifier.padding(end = 8.dp),
            )
          },
        )
      },
      bottomBar = { AdBanner() },
    ) { padding ->
      Box(modifier = Modifier.fillMaxSize()) {
        StageLight(hue = { appHue }, gain = { 0.34f })
        Box(
          modifier =
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
          contentAlignment = Alignment.TopCenter,
        ) {
          Column(
            modifier =
              Modifier.widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            // #1 Hero: Paste/type bulk list + Paste from Clipboard + Search All CTA
            StaggeredEntrance(index = 0, play = playEntrance) {
              BulkQueryCanvas(
                searching = searching,
                keysCount = keysCount,
                separatorMode = separatorMode,
                onCycleSeparatorMode = onCycleSeparatorMode,
                onQueueQueries = onQueueQueries,
                onManageKeys = { onManageKeys(false) },
                queries = bulkQueries,
                draft = bulkDraft,
                onQueriesChange = onBulkQueriesChange,
                onAddQueries = onBulkAddQueries,
                onDraftChange = onBulkDraftChange,
              )
            }

            // Compact library status strip (Found + Queue)
            StaggeredEntrance(index = 1, play = playEntrance) {
              CompactLibrarySummaryStrip(
                found = foundCount,
                remaining = remainingCount,
                stopped = stoppedCount,
                searching = searching,
                onFoundClick = { onFoundSongs(FOUND_HERO_CONTAINER) },
                onRemainingClick = { onSearch(REMAINING_CONTAINER) },
              )
            }

            // Without this, a failed search only shows as "0 found". A missing key has its own
            // banner.
            if (!searching && remainingCount > 0L && keysCount > 0) {
              searchStopReasonText(stopReason, keysCount)?.let { reason ->
                Text(
                  text = reason,
                  modifier = Modifier.padding(horizontal = 4.dp),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }

            // Secondary tools tucked cleanly below (Queue, Review, API Keys)
            StaggeredEntrance(index = 2, play = playEntrance) {
              SecondaryToolsStrip(
                keysCount = keysCount,
                reviewSummary = reviewSummary,
                onOpenSearch = { onSearch(IMPORT_CONTAINER) },
                onReview = onReview,
                onManageKeys = { onManageKeys(true) },
              )
            }
          }
        }
      }
    }
  }
}

@Preview(name = "Light - Populated", showBackground = true)
@Composable
private fun PreviewDashboardScreenLight() {
  DashboardPreview(
    foundCount = 412L,
    remainingCount = 38L,
    keysCount = 3,
    searching = false,
    reviewed = 128,
  )
}

@Preview(
  name = "Dark - Searching",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewDashboardScreenSearchingDark() {
  DashboardPreview(
    foundCount = 124L,
    remainingCount = 86L,
    keysCount = 2,
    searching = true,
    reviewed = 19,
  )
}

@Preview(name = "Empty - No keys", showBackground = true)
@Composable
private fun PreviewDashboardScreenEmpty() {
  DashboardPreview(
    foundCount = 0L,
    remainingCount = 0L,
    keysCount = 0,
    searching = false,
    reviewed = 0,
  )
}

@Preview(name = "Search failed", showBackground = true)
@Composable
private fun PreviewDashboardScreenSearchFailed() {
  DashboardPreview(
    foundCount = 0L,
    remainingCount = 2L,
    keysCount = 2,
    searching = false,
    reviewed = 0,
    stopReason = SearchStopReason.NETWORK_ERROR,
  )
}

@Composable
private fun DashboardPreview(
  foundCount: Long,
  remainingCount: Long,
  keysCount: Int,
  searching: Boolean,
  reviewed: Int,
  stopReason: SearchStopReason? = null,
) {
  AppTheme {
    DashboardScreenContent(
      foundCount = foundCount,
      remainingCount = remainingCount,
      keysCount = keysCount,
      searching = searching,
      stopReason = stopReason,
      reviewSummary = stringResource(R.string.reviewed_of, reviewed, foundCount.toInt()),
      onSearch = {},
      onFoundSongs = {},
      onManageKeys = {},
      onReview = {},
    )
  }
}
