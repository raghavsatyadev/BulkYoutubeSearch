package io.github.raghavsatyadev.bys.ui.found_songs

import androidx.compose.runtime.Composable
import io.github.raghavsatyadev.bys.ui.theme.AppTheme
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetail

internal val previewSampleSongs =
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

@Composable
internal fun FoundSongsPreviewHost(
  songs: List<SongDetail>?,
  query: String = "",
  sort: SongSort = SongSort.Title,
  ascending: Boolean = true,
  selectedArtists: Set<String> = emptySet(),
) {
  AppTheme {
    FoundSongsScreenContent(
      songs = songs,
      query = query,
      onQueryChange = {},
      sort = sort,
      onSortChange = {},
      ascending = ascending,
      onAscendingChange = {},
      selectedArtists = selectedArtists,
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
