package io.github.raghavsatyadev.bys.ui.found_songs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import coil3.compose.AsyncImage
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
import io.github.raghavsatyadev.bys.R
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val ReleaseDateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** "12 Mar 2019" from YouTube's ISO-8601 time, or null when it is missing or unreadable. */
private fun formatReleaseDate(publishedAt: String): String? = runCatching {
  OffsetDateTime.parse(publishedAt).toLocalDate().format(ReleaseDateFormat)
}
  .getOrNull()

@Composable
internal fun SongCard(row: SongRow, onClick: () -> Unit, onDelete: () -> Unit) {
  val song = row.song
  val dark = isDarkEnergy
  GlassPanel(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
  ) {
    ConstraintLayout(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
      val (thumbnail, details, deleteButton) = createRefs()
      AsyncImage(
        model = song.thumbnailHigh.ifEmpty { song.thumbnailLow },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.constrainAs(thumbnail) {
              start.linkTo(parent.start)
              centerVerticallyTo(parent)
            }
            .width(120.dp)
            .aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
      )
      Column(
        modifier =
          Modifier.constrainAs(details) {
            start.linkTo(thumbnail.end, 12.dp)
            end.linkTo(deleteButton.start, 12.dp)
            centerVerticallyTo(parent)
            width = Dimension.fillToConstraints
          },
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          row.title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          row.artist,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val released = remember(song.publishedAt) { formatReleaseDate(song.publishedAt) }
        if (released != null) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              painterResource(R.drawable.ic_event),
              contentDescription = null,
              tint = if (dark) EnergyHue.Gold.darkInk else EnergyHue.Gold.ink,
              modifier = Modifier.size(14.dp),
            )
            Text(
              stringResource(R.string.released_on, released),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      EnergyIconButton(
        onClick = onDelete,
        hue = EnergyHue.Coral,
        modifier =
          Modifier.constrainAs(deleteButton) {
            end.linkTo(parent.end)
            centerVerticallyTo(parent)
          },
      ) {
        Icon(
          painterResource(R.drawable.ic_delete),
          contentDescription = stringResource(R.string.delete_song),
          tint = if (dark) EnergyHue.Coral.darkInk else EnergyHue.Coral.ink,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
