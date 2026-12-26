@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.bys.ui.review

import android.content.res.Configuration
import android.provider.DocumentsContract
import android.text.Html
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.raghavsatyadev.appkit.components.OverflowMenu
import io.github.raghavsatyadev.appkit.components.OverflowMenuItem
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.bys.R
import io.github.raghavsatyadev.bys.ui.components.AppTopBar
import io.github.raghavsatyadev.bys.ui.components.EmptyState
import io.github.raghavsatyadev.bys.ui.components.StatusPill
import io.github.raghavsatyadev.bys.ui.components.reviewItemContainer
import io.github.raghavsatyadev.bys.ui.found_songs.DelayedLoading
import io.github.raghavsatyadev.support.extensions.ImplicitIntentExtensions.shareFile
import io.github.raghavsatyadev.support.models.db.song_review.ReviewVerdict

@Composable
fun ReviewListScreen(viewModel: ReviewViewModel, onBack: () -> Unit, onOpen: (String) -> Unit) {
  val context = LocalContext.current
  val items by viewModel.items.collectAsStateWithLifecycle()
  val visible by viewModel.visible.collectAsStateWithLifecycle()
  val filter by viewModel.filter.collectAsStateWithLifecycle()
  val folder by viewModel.folderUri.collectAsStateWithLifecycle()
  val scanning by viewModel.scanning.collectAsStateWithLifecycle()
  val backupBlocked by viewModel.backupBlocked.collectAsStateWithLifecycle()
  val initialFolder = remember {
    DocumentsContract.buildDocumentUri(
      "com.android.externalstorage.documents",
      "primary:Movies/BYS",
    )
  }
  val pickFolder =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
      uri?.let(viewModel::onFolderPicked)
    }
  // Videos may still be arriving on the phone, so each visit looks again.
  LaunchedEffect(Unit) { viewModel.refresh() }

  ReviewListScreenContent(
    items = items,
    filter = filter,
    folderUri = folder,
    scanning = scanning,
    backupBlocked = backupBlocked,
    onFilterSelect = viewModel::setFilter,
    onBack = onBack,
    onPickFolder = { pickFolder.launch(initialFolder) },
    onBackupNow = {
      viewModel.backupNow { message ->
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
      }
    },
    onExportReviews = { viewModel.exportReviews { file -> context.shareFile(file) } },
    onOpenItem = { item ->
      viewModel.startQueue(item.key)
      onOpen(item.key)
    },
    visibleItems = visible,
  )
}

@Composable
fun ReviewListScreenContent(
  items: List<ReviewItem>?,
  filter: ReviewFilter,
  folderUri: String?,
  scanning: Boolean,
  backupBlocked: Boolean,
  onFilterSelect: (ReviewFilter) -> Unit,
  onBack: () -> Unit,
  onPickFolder: () -> Unit,
  onBackupNow: () -> Unit,
  onExportReviews: () -> Unit,
  onOpenItem: (ReviewItem) -> Unit,
  modifier: Modifier = Modifier,
  visibleItems: List<ReviewItem>? = remember(items, filter) { items?.filter(filter::accepts) },
) {
  val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  val all = items.orEmpty()
  val reviewed = remember(all) { all.reviewedCount() }
  // The loading frame has no rows, so it must not clamp the list's saved position.
  val listState = rememberLazyListState()
  val loadingListState = remember { LazyListState() }

  Scaffold(
    modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
    topBar = {
      AppTopBar(
        title = stringResource(R.string.review_songs),
        subtitle = stringResource(R.string.reviewed_of, reviewed, all.size),
        scrollBehavior = scroll,
        onBack = onBack,
        actions = {
          OverflowMenu(
            items =
              listOf(
                OverflowMenuItem(
                  stringResource(R.string.review_change_folder),
                  painterResource(R.drawable.ic_folder),
                  onClick = onPickFolder,
                ),
                OverflowMenuItem(
                  stringResource(R.string.review_backup_now),
                  painterResource(R.drawable.ic_backup),
                  onClick = onBackupNow,
                ),
                OverflowMenuItem(
                  stringResource(R.string.review_export),
                  painterResource(R.drawable.ic_share),
                  onClick = onExportReviews,
                ),
              )
          )
        },
      )
    },
  ) { padding ->
    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
      // One list, so the cards above the songs scroll away in landscape or with large text.
      LazyColumn(
        state = if (visibleItems == null) loadingListState else listState,
        modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item(key = "header") {
          Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            when {
              folderUri == "" -> PickFolderCard(onPick = onPickFolder)
              scanning -> ScanningRow()
              folderUri != null -> {
                val withLocal = remember(all) { all.count { it.local != null } }
                Text(
                  stringResource(R.string.review_local_found, withLocal, all.size),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
              }
            }
            if (backupBlocked && !folderUri.isNullOrEmpty()) {
              TextButton(
                onClick = onPickFolder,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
              ) {
                Text(
                  stringResource(R.string.review_backup_blocked),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }
            if (!all.isEmpty()) {
              FilterRow(selected = filter, onSelect = onFilterSelect)
            }
          }
        }
        when {
          visibleItems == null ->
            item(key = "loading") {
              DelayedLoading(Modifier.fillMaxWidth().fillParentMaxHeight(0.6f))
            }
          all.isEmpty() ->
            item(key = "no_songs") {
              EmptyState(
                painter = painterResource(R.drawable.ic_library_music),
                title = stringResource(R.string.no_songs_title),
                hint = stringResource(R.string.no_songs_hint),
              )
            }
          visibleItems.isEmpty() ->
            item(key = "no_matches") {
              EmptyState(
                painter = painterResource(R.drawable.ic_compare),
                title = stringResource(R.string.review_empty_title),
                hint = stringResource(R.string.review_empty_hint),
                action =
                  if (filter != ReviewFilter.ALL) {
                    {
                      FilledTonalButton(
                        onClick = { onFilterSelect(ReviewFilter.ALL) },
                        shapes = ButtonDefaults.shapes(),
                      ) {
                        Text(stringResource(R.string.review_show_all))
                      }
                    }
                  } else null,
              )
            }
          else ->
            items(
              items = visibleItems,
              key = { item -> if (item.song.id != 0) item.song.id else item.key },
            ) { item ->
              ReviewRow(
                item = item,
                onClick = { onOpenItem(item) },
                modifier =
                  Modifier.animateItem()
                    .padding(horizontal = 16.dp)
                    .sharedContainer(reviewItemContainer(item.key)),
              )
            }
        }
      }
    }
  }
}

@Preview(name = "Light - All Items", showBackground = true)
@Composable
private fun PreviewReviewListScreenAllLight() {
  ReviewListPreviewHost(items = previewReviewItems, filter = ReviewFilter.ALL)
}

@Preview(
  name = "Dark - Backup Warning",
  showBackground = true,
  uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PreviewReviewListScreenDarkWarning() {
  ReviewListPreviewHost(
    items = previewReviewItems,
    filter = ReviewFilter.NOT_REVIEWED,
    backupBlocked = true,
  )
}

@Preview(name = "Pick Folder Prompt", showBackground = true)
@Composable
private fun PreviewReviewListScreenPickFolder() {
  ReviewListPreviewHost(
    items = previewReviewItems,
    filter = ReviewFilter.NOT_REVIEWED,
    folderUri = "",
  )
}

@Preview(name = "Empty Filter", showBackground = true)
@Composable
private fun PreviewReviewListScreenEmptyFilter() {
  ReviewListPreviewHost(items = previewReviewItems.take(1), filter = ReviewFilter.MATCH)
}

@Preview(name = "Loading", showBackground = true)
@Composable
private fun PreviewReviewListScreenLoading() {
  ReviewListPreviewHost(items = null, filter = ReviewFilter.NOT_REVIEWED)
}

@Preview(name = "No Songs Yet", showBackground = true)
@Composable
private fun PreviewReviewListScreenNoSongs() {
  ReviewListPreviewHost(items = emptyList(), filter = ReviewFilter.NOT_REVIEWED)
}

@Composable
private fun PickFolderCard(onPick: () -> Unit) {
  Card(
    modifier = Modifier.fillMaxWidth().padding(16.dp),
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
  ) {
    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        stringResource(R.string.review_pick_folder_title),
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        stringResource(R.string.review_pick_folder_hint),
        style = MaterialTheme.typography.bodyMedium,
      )
      Button(onClick = onPick, shapes = ButtonDefaults.shapes()) {
        Icon(
          painterResource(R.drawable.ic_folder),
          contentDescription = null,
          modifier = Modifier.size(ButtonDefaults.IconSize),
        )
        Text(
          stringResource(R.string.review_pick_folder),
          modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
        )
      }
    }
  }
}

@Composable
private fun ScanningRow() {
  Row(
    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    LoadingIndicator(modifier = Modifier.size(24.dp))
    Text(stringResource(R.string.review_scanning), style = MaterialTheme.typography.labelMedium)
  }
}

@Composable
private fun FilterRow(selected: ReviewFilter, onSelect: (ReviewFilter) -> Unit) {
  LazyRow(
    contentPadding = PaddingValues(horizontal = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    items(ReviewFilter.entries.toList(), key = { it.name }) { filter ->
      FilterChip(
        selected = filter == selected,
        onClick = { onSelect(filter) },
        label = { Text(filter.label()) },
      )
    }
  }
}

@Composable
private fun ReviewFilter.label(): String =
  stringResource(
    when (this) {
      ReviewFilter.ALL -> R.string.review_filter_all
      ReviewFilter.NOT_REVIEWED -> R.string.review_filter_not_reviewed
      ReviewFilter.REVIEWED -> R.string.review_filter_reviewed
      ReviewFilter.MATCH -> R.string.review_filter_match
      ReviewFilter.REJECTED -> R.string.review_filter_rejected
      ReviewFilter.MISMATCH -> R.string.review_filter_mismatch
    }
  )

internal fun htmlText(text: String): String =
  Html.fromHtml(text, Html.FROM_HTML_MODE_COMPACT)?.toString() ?: text

@Composable
private fun ReviewRow(item: ReviewItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val song = item.song
  Card(
    onClick = onClick,
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AsyncImage(
        model = song.thumbnailLow.ifEmpty { song.thumbnailHigh },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.width(96.dp)
            .aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          item.key,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        val videoTitle = remember(song.title) { htmlText(song.title) }
        // Saying the same words twice adds nothing.
        if (!videoTitle.equals(item.key, ignoreCase = true)) {
          Text(
            videoTitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          VerdictPill(item.review?.verdict)
          if (item.local == null) {
            StatusPill(
              text = stringResource(R.string.review_no_local),
              container = MaterialTheme.colorScheme.surfaceContainerHighest,
              content = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun VerdictPill(verdict: ReviewVerdict?) {
  val colors = MaterialTheme.colorScheme
  when (verdict) {
    ReviewVerdict.MATCH ->
      StatusPill(
        stringResource(R.string.review_filter_match),
        colors.primaryContainer,
        colors.onPrimaryContainer,
      )
    ReviewVerdict.REJECTED ->
      StatusPill(
        stringResource(R.string.review_filter_rejected),
        colors.tertiaryContainer,
        colors.onTertiaryContainer,
      )
    ReviewVerdict.MISMATCH ->
      StatusPill(
        stringResource(R.string.review_filter_mismatch),
        colors.errorContainer,
        colors.onErrorContainer,
      )
    null ->
      StatusPill(
        stringResource(R.string.review_filter_not_reviewed),
        colors.surfaceContainerHighest,
        colors.onSurfaceVariant,
      )
  }
}
