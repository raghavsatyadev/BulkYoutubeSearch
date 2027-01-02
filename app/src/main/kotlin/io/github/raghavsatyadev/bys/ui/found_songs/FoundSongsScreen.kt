@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.found_songs

import android.content.Context
import android.content.res.Configuration
import android.text.Html
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.components.rememberHideOnScroll
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.EnergySnackbarHost
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.motion.ENTRANCE_DURATION_MILLIS
import io.github.raghavsatyadev.appkit.motion.StaggeredEntrance
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.motion.staggerDelayMillis
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.AppViewModel
import io.github.raghavsatyadev.bys.ui.components.AdBanner
import io.github.raghavsatyadev.bys.ui.components.AppTopBar
import io.github.raghavsatyadev.bys.ui.components.EmptyState
import io.github.raghavsatyadev.support.models.db.song_detail.SongDetail
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What the found songs are ordered by. Songs without a known release date always sort last. */
enum class SongSort {
  Title,
  Artist,
  Release,
}

/** A song with its HTML-decoded text, so filtering and sorting never decode per comparison. */
internal data class SongRow(val song: SongDetail, val title: String, val artist: String)

private val ArtistSetSaver =
  listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() })

@Composable
fun FoundSongsScreen(
  viewModel: AppViewModel,
  onBack: () -> Unit,
  onPlay: (SongDetail, Context) -> Unit,
) {
  val songs by viewModel.foundSongs.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val snackbar = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val removed = stringResource(R.string.song_removed)
  val undo = stringResource(R.string.undo)

  LaunchedEffect(Unit) { viewModel.backfillReleaseDates() }

  // Every choice survives rotation.
  var query by rememberSaveable { mutableStateOf("") }
  var selectedArtists by
    rememberSaveable(stateSaver = ArtistSetSaver) { mutableStateOf(emptySet<String>()) }
  var sort by rememberSaveable { mutableStateOf(SongSort.Title) }
  var ascending by rememberSaveable { mutableStateOf(true) }
  var showArtistSheet by rememberSaveable { mutableStateOf(false) }

  var entranceDone by rememberSaveable { mutableStateOf(false) }
  LaunchedEffect(songs != null) {
    if (songs != null && !entranceDone) {
      delay((ENTRANCE_DURATION_MILLIS + staggerDelayMillis(songs!!.size)).toLong())
      entranceDone = true
    }
  }

  FoundSongsScreenContent(
    songs = songs,
    query = query,
    onQueryChange = { query = it },
    sort = sort,
    onSortChange = { sort = it },
    ascending = ascending,
    onAscendingChange = { ascending = it },
    selectedArtists = selectedArtists,
    onToggleArtist = { artist ->
      selectedArtists =
        if (artist in selectedArtists) selectedArtists - artist else selectedArtists + artist
    },
    onRemoveArtist = { selectedArtists = selectedArtists - it },
    onClearArtists = { selectedArtists = emptySet() },
    showArtistSheet = showArtistSheet,
    onOpenArtistSheet = { showArtistSheet = true },
    onDismissArtistSheet = { showArtistSheet = false },
    onBack = onBack,
    onSongClick = { song -> onPlay(song, context) },
    onDeleteSong = { song ->
      // Removing is a correction: a plain reject buzz and an undo, no flourish.
      haptic.performHapticFeedback(HapticFeedbackType.Reject)
      viewModel.deleteSong(song)
      scope.launch {
        if (
          snackbar.showSnackbar(removed, undo, withDismissAction = true) ==
            SnackbarResult.ActionPerformed
        ) {
          viewModel.restoreSong(song)
        }
      }
    },
    playEntrance = !entranceDone,
    snackbarHostState = snackbar,
  )
}

@Composable
fun FoundSongsScreenContent(
  songs: List<SongDetail>?,
  query: String,
  onQueryChange: (String) -> Unit,
  sort: SongSort,
  onSortChange: (SongSort) -> Unit,
  ascending: Boolean,
  onAscendingChange: (Boolean) -> Unit,
  selectedArtists: Set<String>,
  onToggleArtist: (String) -> Unit,
  onRemoveArtist: (String) -> Unit,
  onClearArtists: () -> Unit,
  showArtistSheet: Boolean,
  onOpenArtistSheet: () -> Unit,
  onDismissArtistSheet: () -> Unit,
  onBack: () -> Unit,
  onSongClick: (SongDetail) -> Unit,
  onDeleteSong: (SongDetail) -> Unit,
  modifier: Modifier = Modifier,
  playEntrance: Boolean = false,
  snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
  val rows =
    remember(songs) { songs?.map { SongRow(it, it.title.fromHtml(), it.artist.fromHtml()) } }
  // Artists with the most songs first, so the likely picks are at the top of the sheet.
  val artists =
    remember(rows) {
      rows
        .orEmpty()
        .groupingBy { it.artist }
        .eachCount()
        .entries
        .sortedWith(
          compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() }
        )
        .map { ArtistCount(it.key, it.value) }
    }
  val shown =
    remember(rows, query, selectedArtists, sort, ascending) {
      rows?.let { filterAndSort(it, query, selectedArtists, sort, ascending) }
    }

  // Scrolling down hides the header (there is no top app bar); scrolling up shows it.
  val listState = rememberLazyListState()
  val bars = rememberHideOnScroll()
  var searchFocused by remember { mutableStateOf(false) }
  val atTop by remember {
    derivedStateOf {
      listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
    }
  }
  // Kept while typing a search, and at the top of the list, where there is nothing to make room
  // for.
  val showHeader = bars.visible || searchFocused || atTop
  val animate = animationsEnabled()
  val hasSongs = !songs.isNullOrEmpty()

  EnergyScaffold(
    modifier = modifier,
    topBar = {
      // Nothing to search yet: a plain bar keeps the title and the way back.
      if (!hasSongs) {
        AppTopBar(
          title = stringResource(R.string.found_songs),
          scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(),
          onBack = onBack,
        )
      }
    },
    snackbarHost = { EnergySnackbarHost(snackbarHostState) },
    bottomBar = { AdBanner() },
  ) { padding ->
    val layoutDirection = LocalLayoutDirection.current
    val startInset = padding.calculateStartPadding(layoutDirection)
    val endInset = padding.calculateEndPadding(layoutDirection)
    val list = shown
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      StageLight(hue = { EnergyHue.Emerald }, gain = { 0.30f })
      when {
        list == null -> DelayedLoading(Modifier.fillMaxSize().padding(padding))
        !hasSongs ->
          EmptyState(
            painter = painterResource(R.drawable.ic_library_music),
            title = stringResource(R.string.no_songs_title),
            hint = stringResource(R.string.no_songs_hint),
            hue = EnergyHue.Emerald,
            modifier =
              Modifier.widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
          )
        else ->
          Column(
            modifier =
              Modifier.widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .nestedScroll(bars.connection)
          ) {
            AnimatedVisibility(
              visible = showHeader,
              enter = if (animate) expandVertically() + fadeIn() else EnterTransition.None,
              exit = if (animate) shrinkVertically() + fadeOut() else ExitTransition.None,
            ) {
              FoundSongsHeader(
                query = query,
                onQueryChange = onQueryChange,
                onSearchFocus = { searchFocused = it },
                shownCount = list.size,
                onBack = onBack,
                sort = sort,
                ascending = ascending,
                onSort = onSortChange,
                onDirection = onAscendingChange,
                // One artist leaves nothing to choose between.
                showArtistFilter = artists.size > 1,
                selectedArtists = selectedArtists,
                onOpenArtists = onOpenArtistSheet,
                onRemoveArtist = onRemoveArtist,
                modifier = Modifier.padding(start = startInset, end = endInset),
              )
            }
            if (list.isEmpty()) {
              EmptyState(
                painter = painterResource(R.drawable.ic_search),
                title = stringResource(R.string.no_matches_title),
                hint = stringResource(R.string.no_matches_hint),
                hue = EnergyHue.Emerald,
                modifier =
                  Modifier.verticalScroll(rememberScrollState())
                    .padding(
                      start = startInset,
                      end = endInset,
                      bottom = padding.calculateBottomPadding(),
                    ),
              )
            } else {
              LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                  PaddingValues(
                    start = startInset + 16.dp,
                    end = endInset + 16.dp,
                    top = 8.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp,
                  ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                itemsIndexed(list, key = { _, row -> row.song.id }) { index, row ->
                  StaggeredEntrance(
                    index = index,
                    play = playEntrance,
                    modifier = Modifier.animateItem(),
                  ) {
                    SongCard(
                      row = row,
                      onClick = { onSongClick(row.song) },
                      onDelete = { onDeleteSong(row.song) },
                    )
                  }
                }
              }
            }
          }
      }
    }
  }

  // Outside the header, which hides on scroll and would close the sheet with it.
  if (showArtistSheet) {
    ArtistFilterSheet(
      artists = artists,
      selected = selectedArtists,
      onToggle = onToggleArtist,
      onClear = onClearArtists,
      onDismiss = onDismissArtistSheet,
    )
  }
}

@Preview(name = "Light - Populated", showBackground = true)
@Composable
private fun PreviewFoundSongsScreenPopulatedLight() {
  FoundSongsPreviewHost(songs = previewSampleSongs)
}

@Preview(
  name = "Dark - Filtered",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewFoundSongsScreenFilteredDark() {
  FoundSongsPreviewHost(
    songs = previewSampleSongs,
    query = "Run",
    sort = SongSort.Release,
    ascending = false,
    selectedArtists = setOf("AURORA"),
  )
}

@Preview(name = "Empty", showBackground = true)
@Composable
private fun PreviewFoundSongsScreenEmpty() {
  FoundSongsPreviewHost(songs = emptyList())
}

@Preview(name = "No Matches", showBackground = true)
@Composable
private fun PreviewFoundSongsScreenNoMatches() {
  FoundSongsPreviewHost(songs = previewSampleSongs, query = "acoustic live")
}

private fun filterAndSort(
  rows: List<SongRow>,
  query: String,
  artists: Set<String>,
  sort: SongSort,
  ascending: Boolean,
): List<SongRow> {
  val needle = query.trim()
  val filtered = rows.filter { row ->
    (artists.isEmpty() || row.artist in artists) &&
      (needle.isEmpty() ||
        row.title.contains(needle, ignoreCase = true) ||
        row.artist.contains(needle, ignoreCase = true))
  }
  val byKey: Comparator<SongRow> =
    when (sort) {
      SongSort.Title -> compareBy { it.title.lowercase() }
      SongSort.Artist ->
        compareBy<SongRow> { it.artist.lowercase() }.thenBy { it.title.lowercase() }
      SongSort.Release -> compareBy { it.song.publishedAt }
    }
  val directed = if (ascending) byKey else byKey.reversed()
  // Unknown release dates go last either way: they carry no order.
  return if (sort == SongSort.Release) {
    filtered.sortedWith(compareBy<SongRow> { it.song.publishedAt.isEmpty() }.then(directed))
  } else {
    filtered.sortedWith(directed)
  }
}

private fun String.fromHtml(): String =
  Html.fromHtml(this, Html.FROM_HTML_MODE_COMPACT)?.toString() ?: this

/** Shows a loading indicator only if the wait passes ~400 ms, so a fast load never flashes. */
@Composable
fun DelayedLoading(modifier: Modifier = Modifier) {
  val inspecting = LocalInspectionMode.current
  var show by remember { mutableStateOf(inspecting) }
  LaunchedEffect(inspecting) {
    if (!inspecting) {
      delay(400)
      show = true
    }
  }
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    if (show) EnergyOpenRing(size = 44.dp)
  }
}
