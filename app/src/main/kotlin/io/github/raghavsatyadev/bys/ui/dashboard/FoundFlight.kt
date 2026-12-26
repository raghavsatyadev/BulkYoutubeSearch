package io.github.raghavsatyadev.bys.ui.dashboard

import android.content.res.Configuration
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.LocalFlyToTargetState
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import kotlinx.coroutines.delay

/** Where a found video leaves from: the queue ("Remaining") tile. */
internal const val QUEUE_FLY_SOURCE = "bys-queue-source"

/** Where it lands: the "Found" tile. */
internal const val FOUND_FLY_TARGET = "bys-found-target"

private const val FLIGHT_MILLIS = 480
private const val MAX_BURST = 3
private const val MAX_IN_FLIGHT = 3
private const val BURST_GAP_MILLIS = 90L
private const val CREDIT_TTL_MILLIS = 1_500L
private const val SETTLE_MILLIS = 250L

/**
 * Pairs a real fall of the queue with a real rise of the found count. The two numbers come from two
 * database flows, so either may arrive first; a flight is earned only when both moved. A first load
 * (found rises while the queue does not fall) therefore never flies.
 */
private class FlightLedger(private var found: Long, private var remaining: Long) {
  private var foundCredit = 0L
  private var queueCredit = 0L
  private var touched = 0L

  /** Records the new counts and returns how many videos have earned a flight. */
  fun update(newFound: Long, newRemaining: Long): Int {
    val now = SystemClock.elapsedRealtime()
    if (now - touched > CREDIT_TTL_MILLIS) {
      foundCredit = 0L
      queueCredit = 0L
    }
    touched = now
    if (newFound > found) foundCredit += newFound - found
    if (newRemaining < remaining) queueCredit += remaining - newRemaining
    found = newFound
    remaining = newRemaining
    val pairs = minOf(foundCredit, queueCredit)
    foundCredit -= pairs
    queueCredit -= pairs
    return pairs.coerceAtMost(MAX_BURST.toLong()).toInt()
  }
}

/**
 * The "Found" figure to show. When a search really moves videos from the queue to found, small note
 * tokens fly from the queue tile to the found tile (at most [MAX_BURST] at a time, at most
 * [MAX_IN_FLIGHT] in the air), and the figure catches up as they land. Anything else (first load, a
 * delete, reduced motion, no host) shows the real figure at once. The figure always ends on the
 * real count.
 */
@Composable
internal fun rememberFlownFoundCount(found: Long, remaining: Long): Long {
  val fly = LocalFlyToTargetState.current ?: return found
  val enabled = animationsEnabled()
  var shown by remember { mutableLongStateOf(found) }
  var inFlight by remember { mutableIntStateOf(0) }
  val ledger = remember { FlightLedger(found, remaining) }
  val latestFound by rememberUpdatedState(found)

  LaunchedEffect(fly, found, remaining) {
    val earned = ledger.update(found, remaining)
    val count = earned.coerceAtMost(MAX_IN_FLIGHT - inFlight)
    repeat(count) { index ->
      if (index > 0) delay(BURST_GAP_MILLIS)
      inFlight += 1
      fly.launch(
        sourceKey = QUEUE_FLY_SOURCE,
        targetKey = FOUND_FLY_TARGET,
        maxDurationMillis = FLIGHT_MILLIS,
        onLand = {
          inFlight -= 1
          shown = if (inFlight == 0) latestFound else minOf(latestFound, shown + 1)
        },
      ) {
        FoundFlightToken()
      }
    }
  }
  // Nothing is flying for the change (or it was a drop): show the real figure.
  LaunchedEffect(shown, found, remaining, inFlight, enabled) {
    if (shown != found && inFlight == 0) {
      if (enabled && found > shown && remaining > 0 && shown > 0) {
        delay(SETTLE_MILLIS)
      }
      shown = found
    }
  }
  return shown
}

/** A small rounded note: built from Box, never a Surface, so it takes no taps on its way. */
@Composable
internal fun FoundFlightToken(modifier: Modifier = Modifier) {
  val scheme = MaterialTheme.colorScheme
  Box(
    modifier = modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(scheme.secondary),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      painter = painterResource(R.drawable.ic_library_music),
      contentDescription = null,
      tint = scheme.onSecondary,
      modifier = Modifier.size(16.dp),
    )
  }
}

@Preview(name = "Flight token light", showBackground = true)
@Composable
private fun PreviewFoundFlightTokenLight() {
  AppTheme(darkTheme = false) { FoundFlightToken(Modifier.padding(16.dp)) }
}

@Preview(
  name = "Flight token dark",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewFoundFlightTokenDark() {
  AppTheme(darkTheme = true) { FoundFlightToken(Modifier.padding(16.dp)) }
}
