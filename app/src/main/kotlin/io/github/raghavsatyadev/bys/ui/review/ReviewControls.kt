package io.github.raghavsatyadev.bys.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.OnEnergy
import io.github.raghavsatyadev.appkit.energy.fill
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.support.models.db.song_review.ReviewVerdict

/**
 * Borealis glass review control deck under the videos: prev/next glass buttons flanking equal-width
 * semantic verdict buttons (Coral Mismatch, Gold Rejected, Emerald Match).
 */
@Composable
internal fun ReviewControls(
  verdict: ReviewVerdict?,
  hasPrevious: Boolean,
  hasNext: Boolean,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onMark: (ReviewVerdict) -> Unit,
) {
  GlassPanel(
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      EnergyIconButton(onClick = onPrevious, enabled = hasPrevious) {
        Icon(
          painterResource(R.drawable.ic_skip_previous),
          contentDescription = stringResource(R.string.review_previous),
        )
      }
      VerdictButton(
        text = stringResource(R.string.review_mark_mismatch),
        icon = R.drawable.ic_close,
        selected = verdict == ReviewVerdict.MISMATCH,
        hue = EnergyHue.Coral,
        onClick = { onMark(ReviewVerdict.MISMATCH) },
        modifier = Modifier.weight(1f),
      )
      VerdictButton(
        text = stringResource(R.string.review_mark_rejected),
        icon = R.drawable.ic_playlist_remove,
        selected = verdict == ReviewVerdict.REJECTED,
        hue = EnergyHue.Gold,
        onClick = { onMark(ReviewVerdict.REJECTED) },
        modifier = Modifier.weight(1f),
      )
      VerdictButton(
        text = stringResource(R.string.review_mark_match),
        icon = R.drawable.ic_check,
        selected = verdict == ReviewVerdict.MATCH,
        hue = EnergyHue.Emerald,
        onClick = { onMark(ReviewVerdict.MATCH) },
        modifier = Modifier.weight(1f),
      )
      EnergyIconButton(onClick = onNext, enabled = hasNext) {
        Icon(
          painterResource(R.drawable.ic_skip_next),
          contentDescription = stringResource(R.string.review_next),
        )
      }
    }
  }
}

@Composable
private fun VerdictButton(
  text: String,
  icon: Int,
  selected: Boolean,
  hue: EnergyHue,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val dark = isDarkEnergy
  val shape = RoundedCornerShape(16.dp)
  val fill = remember(hue) { hue.fill() }
  val contentColor = if (selected) OnEnergy else if (dark) hue.darkInk else hue.ink
  val bgModifier =
    if (selected) {
      Modifier.background(Brush.linearGradient(fill))
    } else {
      Modifier.background(hue.core.copy(alpha = if (dark) 0.14f else 0.10f))
        .border(1.dp, hue.core.copy(alpha = if (dark) 0.35f else 0.28f), shape)
    }

  Box(
    modifier =
      modifier
        .heightIn(min = 52.dp)
        .clip(shape)
        .then(bgModifier)
        .clickable(role = Role.Button, onClick = onClick)
        .semantics { this.selected = selected }
        .padding(horizontal = 6.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          painterResource(icon),
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(18.dp),
        )
        if (selected && icon != R.drawable.ic_check) {
          Icon(
            painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(14.dp),
          )
        }
      }
      Text(
        text,
        maxLines = 2,
        softWrap = true,
        textAlign = TextAlign.Center,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        color = contentColor,
      )
    }
  }
}
