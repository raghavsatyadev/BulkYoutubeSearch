package io.github.raghavsatyadev.bys.baselineprofile

import android.content.Intent
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until

internal const val TARGET_APP_ID = "io.github.raghavsatyadev.bys"

private const val UI_WAIT_MS = 5_000L
private const val SHORT_WAIT_MS = 2_000L

/** The app under test; the Gradle module passes the real id of the built variant. */
internal fun benchmarkTargetPackageName(): String =
  InstrumentationRegistry.getArguments().getString("targetAppId")?.takeIf { it.isNotBlank() }
    ?: TARGET_APP_ID

/** Cold start from the launcher icon, then wait until the dashboard is on screen. */
internal fun MacrobenchmarkScope.coldStartDashboard() {
  pressHome()
  startActivityAndWait()
  waitForText("Bulk YouTube Search", UI_WAIT_MS)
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
): Boolean = device.wait(Until.hasObject(By.textContains(text)), timeoutMs)

/** Taps the first match. A fresh install has no keys or songs, so every step may be absent. */
internal fun MacrobenchmarkScope.clickOptional(
  selector: BySelector,
  timeoutMs: Long = SHORT_WAIT_MS,
): Boolean {
  val target = device.wait(Until.findObject(selector), timeoutMs) ?: return false
  target.click()
  device.waitForIdle()
  return true
}

internal fun MacrobenchmarkScope.clickText(text: String, timeoutMs: Long = SHORT_WAIT_MS) =
  clickOptional(By.textContains(text), timeoutMs)

internal fun MacrobenchmarkScope.goBack() {
  device.pressBack()
  device.waitForIdle()
}

/** Flings the first scrollable area down and back up; does nothing when nothing scrolls. */
internal fun MacrobenchmarkScope.scrollMainList(repetitions: Int = 2) {
  val list = device.wait(Until.findObject(By.scrollable(true)), SHORT_WAIT_MS) ?: return
  list.setGestureMargin(device.displayWidth / 5)
  repeat(repetitions) {
    list.fling(Direction.DOWN)
    device.waitForIdle()
  }
  repeat(repetitions) {
    list.fling(Direction.UP)
    device.waitForIdle()
  }
}
