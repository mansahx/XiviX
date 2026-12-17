package com.auramusic.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.auramusic.app.data.download.DownloadItemState
import com.auramusic.app.data.model.SearchFilter
import com.auramusic.app.data.model.Track
import com.auramusic.app.player.PlaybackUiState
import com.auramusic.app.ui.SearchUiState
import com.auramusic.app.ui.components.TrackRow
import com.auramusic.app.ui.i18n.AppStrings
import com.auramusic.app.ui.i18n.LocalStrings

private val DEFAULT_RECOMMENDATIONS = listOf(
    "Hindia — Evaluasi",
    "Tulus — Hati-Hati di Jalan",
    "Bernadya — Satu Bulan",
    "New Order — The Village",
    "The Weeknd — Blinding Lights",
    "Nadin Amizah — Bertaut",
    "Lofi Midnight Beats",
    "YOASOBI"
)

private fun SearchFilter.localizedLabel(strings: AppStrings): String = when (this) {
    SearchFilter.ALL -> strings.filterAll
    SearchFilter.SONGS -> strings.filterSongs
    SearchFilter.VIDEOS -> strings.filterVideos
    SearchFilter.ALBUMS -> strings.filterAlbums
}

@Composable
fun SearchScreen(
    searchState: SearchUiState,
    playbackState: PlaybackUiState,
    favoriteIds: Set<String>,
    downloadStates: Map<String, DownloadItemState>,
    bottomPadding: PaddingValues,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onSubmitSearch: (String?) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onDeleteDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    if (searchState.isEditing) {
        SearchInputView(
            searchState = searchState,
            playbackState = playbackState,
            favoriteIds = favoriteIds,
            downloadStates = downloadStates,
            bottomPadding = bottomPadding,
            onBack = onExitEditMode,
            onQueryChange = onQueryChange,
            onSubmitSearch = onSubmitSearch,
            onRemoveRecent = onRemoveRecent,
            onPlayTrack = onPlayTrack,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onDownloadTrack = onDownloadTrack,
            onDeleteDownload = onDeleteDownload,
            onAddToPlaylist = onAddToPlaylist,
            onToggleFavorite = onToggleFavorite
        )
    } else {
        SearchResultsView(
            searchState = searchState,
            playbackState = playbackState,
            favoriteIds = favoriteIds,
            downloadStates = downloadStates,
            bottomPadding = bottomPadding,
            onTapSearchBar = onEnterEditMode,
            onClearSearch = {
                onQueryChange("")
                onEnterEditMode()
            },
            onSelectFilter = onSelectFilter,
            onPlayTrack = onPlayTrack,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onDownloadTrack = onDownloadTrack,
            onDeleteDownload = onDeleteDownload,
            onAddToPlaylist = onAddToPlaylist,
            onToggleFavorite = onToggleFavorite
        )
    }
}

@Composable
private fun SearchInputView(
    searchState: SearchUiState,
    playbackState: PlaybackUiState,
    favoriteIds: Set<String>,
    downloadStates: Map<String, DownloadItemState>,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String?) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onDeleteDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val strings = LocalStrings.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val filteredHistory = remember(searchState.recentSearches, searchState.query) {
        val q = searchState.query.trim()
        if (q.isEmpty()) searchState.recentSearches
        else searchState.recentSearches.filter { it.contains(q, ignoreCase = true) }
    }

    val displaySuggestions = remember(searchState.suggestions, searchState.query) {
        if (searchState.query.isBlank()) DEFAULT_RECOMMENDATIONS
        else searchState.suggestions
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Sleek dark cobalt-bordered search field
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        focusManager.clearFocus()
                        if (searchState.results.isNotEmpty() || searchState.topResult != null) {
                            onBack()
                        } else {
                            onQueryChange("")
                        }
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchState.query.isEmpty()) {
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = searchState.query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                focusManager.clearFocus()
                                onSubmitSearch(null)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }

                if (searchState.query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            )
        ) {
            // Search History (clean flat rows + hairline dividers)
            if (filteredHistory.isNotEmpty()) {
                item(key = "history_hdr") {
                    Text(
                        text = strings.searchHistory,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                itemsIndexed(filteredHistory, key = { _, q -> "h_$q" }) { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                focusManager.clearFocus()
                                onSubmitSearch(item)
                            }
                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemoveRecent(item) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(onClick = { onQueryChange(item) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Rounded.NorthWest,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    if (idx < filteredHistory.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }

                item(key = "h_gap") { Spacer(modifier = Modifier.height(14.dp)) }
            }

            // Live Suggestions / Recommendations
            item(key = "sug_hdr") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (searchState.query.isBlank()) strings.recommendations else strings.suggestions,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (searchState.isLoadingSuggestions) {
                        Spacer(modifier = Modifier.width(10.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            itemsIndexed(displaySuggestions, key = { _, s -> "sug_$s" }) { idx, suggestion ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            focusManager.clearFocus()
                            onSubmitSearch(suggestion)
                        }
                        .padding(start = 16.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = suggestion,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onQueryChange(suggestion) }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.NorthWest,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                if (idx < displaySuggestions.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }

            if (searchState.recommendedTracks.isNotEmpty()) {
                item(key = "rec_tracks_hdr") {
                    Text(
                        text = strings.recommendedTracks,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 6.dp)
                    )
                }
                itemsIndexed(searchState.recommendedTracks, key = { _, t -> "st_${t.id}" }) { idx, track ->
                    TrackRow(
                        track = track,
                        isCurrent = playbackState.currentTrack?.id == track.id,
                        isPlaying = playbackState.isPlaying,
                        isFavorite = track.id in favoriteIds,
                        downloadState = downloadStates[track.id],
                        showDivider = idx < searchState.recommendedTracks.lastIndex,
                        onClick = {
                            focusManager.clearFocus()
                            onPlayTrack(track, emptyList())
                        },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onDownload = { onDownloadTrack(track) },
                        onDeleteDownload = { onDeleteDownload(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onToggleFavorite = { onToggleFavorite(track) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultsView(
    searchState: SearchUiState,
    playbackState: PlaybackUiState,
    favoriteIds: Set<String>,
    downloadStates: Map<String, DownloadItemState>,
    bottomPadding: PaddingValues,
    onTapSearchBar: () -> Unit,
    onClearSearch: () -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onDeleteDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val strings = LocalStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clickable(onClick = onTapSearchBar)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = searchState.query.ifBlank { strings.searchPlaceholder },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClearSearch, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Clean Filter Pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchFilter.entries, key = { it.name }) { filter ->
                val selected = searchState.selectedFilter == filter
                Surface(
                    onClick = { onSelectFilter(filter) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (!selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                ) {
                    Text(
                        text = filter.localizedLabel(strings),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }
        }

        when {
            searchState.isSearching -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            searchState.error != null && searchState.topResult == null && searchState.results.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = searchState.error,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 10.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 24.dp
                    )
                ) {
                    searchState.topResult?.let { top ->
                        item(key = "top_hdr") {
                            Text(
                                text = strings.topResult,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        item(key = "top_card") {
                            Surface(
                                onClick = { onPlayTrack(top, emptyList()) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = top.bestArtworkUrl,
                                        contentDescription = top.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = top.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = top.displaySubtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        onClick = { onPlayTrack(top, emptyList()) },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (searchState.results.isNotEmpty()) {
                        item(key = "results_hdr") {
                            Text(
                                text = searchState.selectedFilter.localizedLabel(strings),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp)
                            )
                        }

                        itemsIndexed(searchState.results, key = { _, t -> "res_${t.id}" }) { idx, track ->
                            TrackRow(
                                track = track,
                                isCurrent = playbackState.currentTrack?.id == track.id,
                                isPlaying = playbackState.isPlaying,
                                isFavorite = track.id in favoriteIds,
                                downloadState = downloadStates[track.id],
                                showDivider = idx < searchState.results.lastIndex,
                                onClick = { onPlayTrack(track, emptyList()) },
                                onPlayNext = { onPlayNext(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onDownload = { onDownloadTrack(track) },
                                onDeleteDownload = { onDeleteDownload(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onToggleFavorite = { onToggleFavorite(track) }
                            )
                        }
                    }
                }
            }
        }
    }
}
