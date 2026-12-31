@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyCometPill
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.OnEnergy
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.components.ShapeIcon
import io.github.raghavsatyadev.bys.ui.components.StatusPill
import io.github.raghavsatyadev.support.Constants
import io.github.raghavsatyadev.support.work_manager.SearchStopReason

/** A numbered Borealis glass step; its badge turns into an Emerald tick once done. */
@Composable
internal fun StepCard(
  step: Int,
  title: String,
  done: Boolean,
  content: @Composable ColumnScope.() -> Unit,
) {
  GlassPanel(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    hue = if (done) EnergyHue.Emerald else null,
    glow = { if (done) 0.45f else 0f },
  ) {
    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val fade = AppMotion.effects<Float>()
        AnimatedContent(
          done,
          transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
          label = "step",
        ) { isDone ->
          if (isDone) {
            ShapeIcon(
              painter = painterResource(R.drawable.ic_check),
              container = EnergyHue.Emerald.core,
              content = OnEnergy,
              shape = MaterialShapes.Cookie9Sided,
              size = 34.dp,
            )
          } else {
            StatusPill(
              text = step.toString(),
              hue = LocalAppEnergyHue.current,
            )
          }
        }
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
      }
      content()
    }
  }
}

/** A background search, shown in place as an orbiting laser-comet pill while running. */
@Composable
internal fun WorkStatus(running: Boolean, label: String) {
  val motion = MaterialTheme.motionScheme
  AnimatedVisibility(
    visible = running,
    enter = fadeIn(motion.defaultEffectsSpec()) + expandVertically(motion.defaultSpatialSpec()),
    exit = fadeOut(motion.fastEffectsSpec()) + shrinkVertically(motion.fastSpatialSpec()),
  ) {
    EnergyCometPill(
      text = label,
      active = true,
      hue = LocalAppEnergyHue.current,
    )
  }
}

/**
 * Shows songs skipped by daily search after consecutive empty tries, with a manual Retry action.
 */
@Composable
internal fun StoppedSongsBanner(
  stoppedCount: Long,
  retryEnabled: Boolean,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val dark = isDarkEnergy
  GlassPanel(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    hue = EnergyHue.Gold,
    glow = { 0.35f },
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text =
          pluralStringResource(
            R.plurals.songs_stopped_title,
            stoppedCount.toInt(),
            stoppedCount.toInt(),
            Constants.DB.MAX_EMPTY_SEARCHES,
          ),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (dark) EnergyHue.Gold.darkInk else EnergyHue.Gold.ink,
      )
      Text(
        text = stringResource(R.string.songs_stopped_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      EnergySecondaryButton(
        onClick = onRetry,
        enabled = retryEnabled,
        hue = EnergyHue.Gold,
      ) {
        Icon(
          painterResource(R.drawable.ic_search),
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.retry_stopped_songs))
      }
    }
  }
}

/** Why the last search stopped early, or null when there is nothing to tell the user. */
@Composable
internal fun searchStopReasonText(reason: SearchStopReason?, keysCount: Int): String? =
  when (reason) {
    SearchStopReason.NO_KEYS ->
      if (keysCount > 0) null else stringResource(R.string.search_error_no_keys)
    SearchStopReason.QUOTA_EXHAUSTED -> stringResource(R.string.search_error_quota)
    SearchStopReason.BAD_KEY -> stringResource(R.string.search_error_bad_key)
    SearchStopReason.RATE_LIMITED -> stringResource(R.string.search_error_rate_limited)
    SearchStopReason.NETWORK_ERROR -> stringResource(R.string.search_error_network)
    SearchStopReason.SERVICE_ERROR -> stringResource(R.string.search_error_service)
    SearchStopReason.COMPLETED,
    null -> null
  }
