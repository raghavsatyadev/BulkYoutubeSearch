@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.dashboard

import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.motion.ENTRANCE_DURATION_MILLIS
import io.github.raghavsatyadev.appkit.motion.StaggeredEntrance
import io.github.raghavsatyadev.appkit.motion.staggerDelayMillis
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveThemeToggleButton
import io.github.raghavsatyadev.bys.BuildConfig
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.AppViewModel
import io.github.raghavsatyadev.bys.ui.components.AdBanner
import io.github.raghavsatyadev.bys.ui.components.AppTopBar
import io.github.raghavsatyadev.bys.ui.components.BULK_QUERY_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.FOUND_ACTION_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.FOUND_HERO_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.MANAGE_KEYS_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.REMAINING_CONTAINER
import io.github.raghavsatyadev.bys.ui.components.REVIEW_CONTAINER
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.bys.ui.theme.ThemePrefs
import io.github.raghavsatyadev.bys.ui.theme.savedThemeMode
import io.github.raghavsatyadev.support.Constants.Other.PRIVACY_POLICY_URL
import io.github.raghavsatyadev.support.Constants.Other.YOUTUBE_TERMS_URL
import io.github.raghavsatyadev.support.extensions.ImplicitIntentExtensions.openBrowser
import io.github.raghavsatyadev.support.extensions.ads.AdConsent
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
  viewModel: AppViewModel,
  onSearch: (container: String) -> Unit,
  onQueueQueries: (List<String>) -> Unit = {},
  onFoundSongs: (container: String) -> Unit,
  onManageKeys: () -> Unit,
  onReview: () -> Unit,
  reviewSummary: String,
  onCheckForUpdates: () -> Unit = {},
) {
  val found by viewModel.foundCount.collectAsStateWithLifecycle()
  val remaining by viewModel.remainingCount.collectAsStateWithLifecycle()
  val keys by viewModel.keys.collectAsStateWithLifecycle()
  val oneTime by viewModel.oneTimeRunning.collectAsStateWithLifecycle()
  val periodic by viewModel.periodicRunning.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val theme = savedThemeMode()
  val privacyOptionsRequired by AdConsent.privacyOptionsRequired.collectAsStateWithLifecycle()

  // Time to full display: the dashboard is ready once its first data (the saved keys) has arrived.
  ReportDrawnWhen { keys != null }

  // The tiles cascade in on the first open only, never on the way back.
  var entranceDone by rememberSaveable { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    delay((ENTRANCE_DURATION_MILLIS + staggerDelayMillis(4)).toLong())
    entranceDone = true
  }

  DashboardScreenContent(
    foundCount = found,
    remainingCount = remaining,
    keysCount = keys?.size ?: 0,
    searching = oneTime || periodic,
    reviewSummary = reviewSummary,
    onSearch = onSearch,
    onQueueQueries = viewModel::queueBulkQueries,
    onFoundSongs = onFoundSongs,
    onManageKeys = onManageKeys,
    onReview = onReview,
    playEntrance = !entranceDone,
    themeMode = theme,
    onThemeMode = { ThemePrefs.set(context, it) },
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
  onManageKeys: () -> Unit,
  onReview: () -> Unit,
  modifier: Modifier = Modifier,
  playEntrance: Boolean = false,
  themeMode: AppThemeMode = AppThemeMode.DARK,
  onThemeMode: (AppThemeMode) -> Unit = {},
  privacyOptionsRequired: Boolean = false,
  onPrivacyPolicy: () -> Unit = {},
  onYoutubeTerms: () -> Unit = {},
  onPrivacyOptions: () -> Unit = {},
  showCheckForUpdates: Boolean = false,
  onCheckForUpdates: () -> Unit = {},
) {
  val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  val scheme = MaterialTheme.colorScheme

  Scaffold(
    modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    topBar = {
      AppTopBar(
        title = stringResource(R.string.app_title),
        subtitle = stringResource(R.string.app_subtitle),
        scrollBehavior = scroll,
        actions = {
          ExpressiveThemeToggleButton(
            mode = themeMode,
            onModeChange = onThemeMode,
            toLightLabel = stringResource(R.string.theme_switch_to_light),
            toDarkLabel = stringResource(R.string.theme_switch_to_dark),
          )
          PrivacyMenu(
            themeMode = themeMode,
            onThemeMode = onThemeMode,
            privacyOptionsRequired = privacyOptionsRequired,
            onPrivacyPolicy = onPrivacyPolicy,
            onYoutubeTerms = onYoutubeTerms,
            onPrivacyOptions = onPrivacyOptions,
            showCheckForUpdates = showCheckForUpdates,
            onCheckForUpdates = onCheckForUpdates,
          )
        },
      )
    },
    bottomBar = { AdBanner() },
  ) { padding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 680.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        StaggeredEntrance(index = 0, play = playEntrance) {
          LibraryHeroBento(
            found = foundCount,
            remaining = remainingCount,
            searching = searching,
            onFoundClick = { onFoundSongs(FOUND_HERO_CONTAINER) },
            onRemainingClick = { onSearch(REMAINING_CONTAINER) },
          )
        }

        StaggeredEntrance(index = 1, play = playEntrance) {
          Box(Modifier.sharedContainer(BULK_QUERY_CONTAINER)) {
            BulkQueryCanvas(
              searching = searching,
              onQueueQueries = onQueueQueries,
              onOpenSearch = { onSearch(BULK_QUERY_CONTAINER) },
            )
          }
        }

        StaggeredEntrance(index = 2, play = playEntrance) {
          Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            BentoActionTile(
              title = stringResource(R.string.found_songs),
              subtitle = pluralString(R.plurals.songs_count, foundCount.toInt()),
              painter = painterResource(R.drawable.ic_library_music),
              iconContainer = scheme.secondaryContainer,
              iconContent = scheme.onSecondaryContainer,
              shape = MaterialShapes.Clover4Leaf,
              onClick = { onFoundSongs(FOUND_ACTION_CONTAINER) },
              modifier =
                Modifier.weight(1f).fillMaxHeight().sharedContainer(FOUND_ACTION_CONTAINER),
            )
            BentoActionTile(
              title = stringResource(R.string.manage_keys),
              subtitle = pluralString(R.plurals.keys_count, keysCount),
              painter = painterResource(R.drawable.ic_key),
              iconContainer = scheme.tertiaryContainer,
              iconContent = scheme.onTertiaryContainer,
              shape = MaterialShapes.Gem,
              onClick = onManageKeys,
              modifier = Modifier.weight(1f).fillMaxHeight().sharedContainer(MANAGE_KEYS_CONTAINER),
            )
          }
        }

        StaggeredEntrance(index = 3, play = playEntrance) {
          Box(Modifier.sharedContainer(REVIEW_CONTAINER)) {
            CompactReviewStrip(
              title = stringResource(R.string.review_songs),
              summary = reviewSummary,
              onClick = onReview,
            )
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

@Preview(name = "Empty", showBackground = true)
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

@Composable
private fun DashboardPreview(
  foundCount: Long,
  remainingCount: Long,
  keysCount: Int,
  searching: Boolean,
  reviewed: Int,
) {
  AppTheme {
    DashboardScreenContent(
      foundCount = foundCount,
      remainingCount = remainingCount,
      keysCount = keysCount,
      searching = searching,
      reviewSummary = stringResource(R.string.reviewed_of, reviewed, foundCount.toInt()),
      onSearch = {},
      onFoundSongs = {},
      onManageKeys = {},
      onReview = {},
    )
  }
}

@Composable
private fun pluralString(id: Int, count: Int): String = pluralStringResource(id, count, count)
