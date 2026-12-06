package io.github.raghavsatyadev.bys.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.By
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Collects the baseline and startup profiles. Every step is optional: a fresh emulator has no API
 * keys or found songs, so the flows only touch what is on screen.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {
  @get:Rule val rule = BaselineProfileRule()

  /** Cold start plus the OPEN_DOCUMENT entry, both folded into the startup profile (dex layout). */
  @Test
  fun generateStartupProfile() =
    rule.collect(
      packageName = benchmarkTargetPackageName(),
      includeInStartupProfile = true,
      maxIterations = 5,
      stableIterations = 3,
    ) {
      coldStartDashboard()
      startOpenDocumentEntry()
    }

  /** Cold start, then the journeys that matter most. */
  @Test
  fun generateBaselineProfile() =
    rule.collect(
      packageName = benchmarkTargetPackageName(),
      includeInStartupProfile = false,
      maxIterations = 5,
      stableIterations = 3,
    ) {
      coldStartDashboard()
      dashboardScrollJourney()
      foundSongsJourney()
      searchAndKeysJourney()
      reviewJourney()
    }

  /** Main list: scroll the dashboard tiles. */
  private fun MacrobenchmarkScope.dashboardScrollJourney() {
    scrollMainList()
  }

  /** Detail / player: open Found Songs, scroll, filter by artist, open the first song. */
  private fun MacrobenchmarkScope.foundSongsJourney() {
    if (!clickText("Found Songs")) return
    scrollMainList()
    if (clickText("Artists")) goBack() // artist filter sheet
    if (clickOptional(By.desc("Sort songs"))) goBack() // sort menu
    // Tap the first song card: it opens PlayerActivity, and back returns here.
    device.click(device.displayWidth / 2, device.displayHeight * 6 / 10)
    device.waitForIdle()
    if (!waitForText("Found Songs", 1_000)) goBack()
    goBack()
  }

  /** Search / filter: the bulk-query canvas and the API key list. */
  private fun MacrobenchmarkScope.searchAndKeysJourney() {
    if (clickText("Search Songs")) {
      scrollMainList(repetitions = 1)
      goBack()
    }
    if (clickText("Manage API keys")) {
      scrollMainList(repetitions = 1)
      goBack()
    }
  }

  /** Review: the list and its filter chips. */
  private fun MacrobenchmarkScope.reviewJourney() {
    if (!clickText("Review songs")) return
    clickText("Not reviewed")
    clickText("All")
    scrollMainList(repetitions = 1)
    goBack()
  }
}
