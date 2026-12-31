@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.raghavsatyadev.bys.ui.found_songs

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyCheckbox
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergySheet
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import kotlinx.coroutines.launch

/** An artist and how many of the found songs are theirs. */
internal data class ArtistCount(val name: String, val songs: Int)

/**
 * Pick any number of artists. Each tick filters the list behind the sheet at once; Done only closes
 * the sheet. The list keeps its most-songs-first order, so a row never moves under the finger.
 */
@Composable
internal fun ArtistFilterSheet(
  artists: List<ArtistCount>,
  selected: Set<String>,
  onToggle: (String) -> Unit,
  onClear: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val scope = rememberCoroutineScope()
  val keyboard = LocalSoftwareKeyboardController.current
  val close: () -> Unit = {
    keyboard?.hide()
    scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
  }
  var search by rememberSaveable { mutableStateOf("") }
  val matches =
    remember(artists, search) {
      val needle = search.trim()
      if (needle.isEmpty()) artists else artists.filter { it.name.contains(needle, true) }
    }

  EnergySheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    ArtistFilterContent(
      matches = matches,
      selected = selected,
      search = search,
      onSearchChange = { search = it },
      onSearchDone = { keyboard?.hide() },
      onToggle = onToggle,
      onClear = onClear,
      onDone = close,
    )
  }
}

/** The sheet's body, apart from the sheet itself so previews can show it. */
@Composable
private fun ArtistFilterContent(
  matches: List<ArtistCount>,
  selected: Set<String>,
  search: String,
  onSearchChange: (String) -> Unit,
  onSearchDone: () -> Unit,
  onToggle: (String) -> Unit,
  onClear: () -> Unit,
  onDone: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier.fillMaxWidth().imePadding()) {
    Text(
      stringResource(R.string.filter_by_artist),
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 24.dp),
    )
    ArtistSearchField(
      value = search,
      onValueChange = onSearchChange,
      onSearch = onSearchDone,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    )
    if (matches.isEmpty()) {
      Text(
        stringResource(R.string.no_artists_match),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
      )
    }
    LazyColumn(
      modifier = Modifier.weight(1f, fill = false),
      contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
      items(matches, key = { it.name }) { artist ->
        ArtistRow(
          artist = artist,
          checked = artist.name in selected,
          onToggle = { onToggle(artist.name) },
        )
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      EnergyGhostButton(
        onClick = onClear,
        enabled = selected.isNotEmpty(),
      ) {
        Text(stringResource(R.string.clear_all))
      }
      EnergyButton(onClick = onDone, hue = EnergyHue.Emerald) {
        Text(stringResource(R.string.done))
      }
    }
  }
}

@Composable
private fun ArtistSearchField(
  value: String,
  onValueChange: (String) -> Unit,
  onSearch: () -> Unit,
  modifier: Modifier = Modifier,
) {
  EnergyTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier,
    singleLine = true,
    hue = EnergyHue.Emerald,
    placeholder = stringResource(R.string.search_artists),
    leadingIcon = {
      Icon(
        painterResource(R.drawable.ic_search),
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
    },
    trailingIcon =
      if (value.isNotEmpty()) {
        {
          EnergyIconButton(onClick = { onValueChange("") }, size = 34.dp) {
            Icon(
              painterResource(R.drawable.ic_close),
              contentDescription = stringResource(R.string.clear_search),
              modifier = Modifier.size(16.dp),
            )
          }
        }
      } else {
        null
      },
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
  )
}

@Composable
private fun ArtistRow(artist: ArtistCount, checked: Boolean, onToggle: () -> Unit) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
        .padding(horizontal = 8.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    EnergyCheckbox(checked = checked, onCheckedChange = null, hue = EnergyHue.Emerald)
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        artist.name,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        pluralStringResource(R.plurals.songs_count, artist.songs, artist.songs),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

private val previewArtists =
  listOf(
    ArtistCount("AURORA", 7),
    ArtistCount("Khruangbin", 4),
    ArtistCount("Nujabes", 2),
    ArtistCount("Daft Punk", 1),
  )

@Composable
private fun ArtistFilterPreview() {
  AppTheme {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
      ArtistFilterContent(
        matches = previewArtists,
        selected = setOf("AURORA", "Nujabes"),
        search = "",
        onSearchChange = {},
        onSearchDone = {},
        onToggle = {},
        onClear = {},
        onDone = {},
      )
    }
  }
}

@Preview(name = "Artist filter light", showBackground = true)
@Composable
private fun PreviewArtistFilterLight() = ArtistFilterPreview()

@Preview(
  name = "Artist filter dark",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewArtistFilterDark() = ArtistFilterPreview()
