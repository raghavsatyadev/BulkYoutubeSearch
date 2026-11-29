package io.github.raghavsatyadev.bys.ui.found_songs

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetail

private val sampleSongs =
  listOf(
    SongDetail(
      id = 1,
      artist = "M83",
      title = "Midnight City (Official Video)",
      link = "https://www.youtube.com/watch?v=dX3k_QDnzHE",
      publishedAt = "2011-10-17T15:00:00Z",
      oldTitle = "M83 - Midnight City",
    ),
    SongDetail(
      id = 2,
      artist = "AURORA",
      title = "Runaway",
      link = "https://www.youtube.com/watch?v=d_HlPboLRL8",
      publishedAt = "2015-02-26T10:00:00Z",
      oldTitle = "AURORA - Runaway",
    ),
    SongDetail(
      id = 3,
      artist = "AURORA",
      title = "Cure For Me",
      link = "https://www.youtube.com/watch?v=K17df81RL9Y",
      publishedAt = "2021-07-08T16:00:00Z",
      oldTitle = "AURORA - Cure For Me",
    ),
    SongDetail(
      id = 4,
      artist = "Chvrches",
      title = "The Mother We Share",
      link = "https://www.youtube.com/watch?v=_mTRvJ9fugM",
      publishedAt = "",
      oldTitle = "Chvrches - The Mother We Share",
    ),
  )

@Preview(name = "Light - Populated", showBackground = true)
@Composable
fun FoundSongsScreenPopulatedLightPreview() {
  AppTheme {
    FoundSongsScreenContent(
      songs = sampleSongs,
      query = "",
      onQueryChange = {},
      sort = SongSort.Title,
      onSortChange = {},
      ascending = true,
      onAscendingChange = {},
      selectedArtists = emptySet(),
      onToggleArtist = {},
      onRemoveArtist = {},
      onClearArtists = {},
      showArtistSheet = false,
      onOpenArtistSheet = {},
      onDismissArtistSheet = {},
      onBack = {},
      onSongClick = {},
      onDeleteSong = {},
    )
  }
}

@Preview(
  name = "Dark - Filtered",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun FoundSongsScreenFilteredDarkPreview() {
  AppTheme {
    FoundSongsScreenContent(
      songs = sampleSongs,
      query = "Run",
      onQueryChange = {},
      sort = SongSort.Release,
      onSortChange = {},
      ascending = false,
      onAscendingChange = {},
      selectedArtists = setOf("AURORA"),
      onToggleArtist = {},
      onRemoveArtist = {},
      onClearArtists = {},
      showArtistSheet = false,
      onOpenArtistSheet = {},
      onDismissArtistSheet = {},
      onBack = {},
      onSongClick = {},
      onDeleteSong = {},
    )
  }
}

@Preview(name = "Empty", showBackground = true)
@Composable
fun FoundSongsScreenEmptyPreview() {
  AppTheme {
    FoundSongsScreenContent(
      songs = emptyList(),
      query = "",
      onQueryChange = {},
      sort = SongSort.Title,
      onSortChange = {},
      ascending = true,
      onAscendingChange = {},
      selectedArtists = emptySet(),
      onToggleArtist = {},
      onRemoveArtist = {},
      onClearArtists = {},
      showArtistSheet = false,
      onOpenArtistSheet = {},
      onDismissArtistSheet = {},
      onBack = {},
      onSongClick = {},
      onDeleteSong = {},
    )
  }
}

@Preview(name = "No Matches", showBackground = true)
@Composable
fun FoundSongsScreenNoMatchesPreview() {
  AppTheme {
    FoundSongsScreenContent(
      songs = sampleSongs,
      query = "acoustic live",
      onQueryChange = {},
      sort = SongSort.Title,
      onSortChange = {},
      ascending = true,
      onAscendingChange = {},
      selectedArtists = emptySet(),
      onToggleArtist = {},
      onRemoveArtist = {},
      onClearArtists = {},
      showArtistSheet = false,
      onOpenArtistSheet = {},
      onDismissArtistSheet = {},
      onBack = {},
      onSongClick = {},
      onDeleteSong = {},
    )
  }
}
