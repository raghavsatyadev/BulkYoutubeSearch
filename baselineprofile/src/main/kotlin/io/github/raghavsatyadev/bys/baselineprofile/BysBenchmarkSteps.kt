package io.github.raghavsatyadev.bys.baselineprofile

import android.content.Intent
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import io.github.raghavsatyadev.appkit.benchmark.BenchmarkEnvironment
import io.github.raghavsatyadev.appkit.benchmark.waitForAppForeground

internal const val TARGET_APP_ID = "io.github.raghavsatyadev.bys"

private const val UI_WAIT_MS = 5_000L
private const val SHORT_WAIT_MS = 2_000L

/**
 * The app under test; the Gradle module passes the real id of the built variant through AppKit's
 * `targetAppId` instrumentation argument.
 */
internal fun benchmarkTargetPackageName(): String =
  BenchmarkEnvironment.targetPackage(TARGET_APP_ID).ifBlank { TARGET_APP_ID }

/** Cold start from the launcher icon, then wait until the dashboard is on screen. */
internal fun MacrobenchmarkScope.coldStartDashboard() {
  pressHome()
  startActivityAndWait()
  waitForAppForeground("coldStartDashboard")
  dismissFirstRun()
}

/**
 * Leaves the first-run guide and turns down the logs prompt that opens shortly after it; both cover
 * the app on a fresh install. Fails when the home screen still isn't there, so a blocked run never
 * ships a profile without the main screens.
 */
internal fun MacrobenchmarkScope.dismissFirstRun() {
  clickOptional(By.pkg(packageName).text("Skip"), UI_WAIT_MS)
  clickOptional(By.pkg(packageName).text("Not now"), UI_WAIT_MS)
  check(waitForText("Search in bulk", UI_WAIT_MS)) { "The dashboard never appeared" }
}

/**
 * The only other entry point in the manifest: the OPEN_DOCUMENT intent filter on MainActivity. The
 * app has no deep links, share targets, widgets or notification entries.
 */
internal fun MacrobenchmarkScope.startOpenDocumentEntry() {
  pressHome()
  startActivityAndWait(
    Intent(Intent.ACTION_OPEN_DOCUMENT).setPackage(packageName).addCategory(Intent.CATEGORY_DEFAULT)
  )
  waitForText("Bulk YouTube Search", UI_WAIT_MS)
}

internal fun MacrobenchmarkScope.waitForText(
  text: String,
  timeoutMs: Long = SHORT_WAIT_MS,
): Boolean = device.wait(Until.hasObject(By.pkg(packageName).textContains(text)), timeoutMs)

/** Taps the first match. A fresh install has no keys or songs, so every step may be absent. */
internal fun MacrobenchmarkScope.clickOptional(
  selector: BySelector,
  timeoutMs: Long = SHORT_WAIT_MS,
): Boolean {
  if (!device.wait(Until.hasObject(selector), timeoutMs)) return false
  val clicked = onFresh(selector) { it.click() }
  device.waitForIdle()
  return clicked
}

internal fun MacrobenchmarkScope.clickText(text: String, timeoutMs: Long = SHORT_WAIT_MS) =
  clickOptional(By.pkg(packageName).textContains(text), timeoutMs)

internal fun MacrobenchmarkScope.goBack() {
  device.pressBack()
  device.waitForIdle()
}

/** Flings the first scrollable area down and back up; does nothing when nothing scrolls. */
internal fun MacrobenchmarkScope.scrollMainList(repetitions: Int = 2) {
  val scrollable = By.pkg(packageName).scrollable(true)
  if (!device.wait(Until.hasObject(scrollable), SHORT_WAIT_MS)) return
  listOf(Direction.DOWN, Direction.UP).forEach { direction ->
    repeat(repetitions) {
      onFresh(scrollable) {
        it.setGestureMargin(device.displayWidth / 5)
        it.fling(direction)
      }
      device.waitForIdle()
    }
  }
}

/**
 * Finds the object afresh for every try: a recomposition or screen transition between the find and
 * the use leaves a held UiObject2 stale. False when nothing matches.
 */
private fun MacrobenchmarkScope.onFresh(
  selector: BySelector,
  action: (UiObject2) -> Unit,
): Boolean {
  repeat(3) {
    val target = device.findObject(selector) ?: return false
    try {
      action(target)
      return true
    } catch (_: StaleObjectException) {
      device.waitForIdle()
    }
  }
  return false
}
