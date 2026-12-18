package com.auramusic.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.auramusic.app.data.download.DownloadItemState
import com.auramusic.app.data.model.BrowseDetailResult
import com.auramusic.app.data.model.BrowseItemType
import com.auramusic.app.data.model.SearchBrowseItem
import com.auramusic.app.data.model.SearchFilter
import com.auramusic.app.data.model.Track
import com.auramusic.app.player.PlaybackUiState
import com.auramusic.app.ui.SearchUiState
import com.auramusic.app.ui.components.TrackRow
import com.auramusic.app.ui.i18n.AppLanguage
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

private data class SearchMoodCardData(
    val id: String,
    val labelId: String,
    val labelEn: String,
    val query: String,
    val colors: List<Color>
) {
    fun label(lang: AppLanguage): String = if (lang == AppLanguage.INDONESIAN) labelId else labelEn
}

private val SEARCH_MOOD_CARDS = listOf(
    SearchMoodCardData("trending", "Trending", "Trending", "Top Music Hits Official Audio", listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6))),
    SearchMoodCardData("indonesia", "Hits Indonesia", "Indonesia Hits", "Lagu Indonesia Populer Hits", listOf(Color(0xFF0F2B5B), Color(0xFF2563EB))),
    SearchMoodCardData("pop", "Pop", "Pop", "Global Pop Hits Songs", listOf(Color(0xFF1E3A8A), Color(0xFF60A5FA))),
    SearchMoodCardData("lofi", "Lo-Fi & Fokus", "Lo-Fi & Focus", "Lofi Hip Hop Chill Beats", listOf(Color(0xFF132A52), Color(0xFF38BDF8))),
    SearchMoodCardData("chill", "Santai", "Chill", "Chill R&B Indie Vibes Songs", listOf(Color(0xFF172554), Color(0xFF818CF8))),
    SearchMoodCardData("rock", "Rock", "Rock", "Alternative Rock Classics Hits", listOf(Color(0xFF1E293B), Color(0xFF3B82F6))),
    SearchMoodCardData("anime", "Anime", "Anime", "Anime OST Opening Songs", listOf(Color(0xFF1D3557), Color(0xFF457B9D))),
    SearchMoodCardData("jazz", "Jazz", "Jazz", "Smooth Jazz Coffee Music", listOf(Color(0xFF0B2545), Color(0xFF134074))),
    SearchMoodCardData("hiphop", "Hip-Hop", "Hip-Hop", "Hip Hop Rap Top Hits", listOf(Color(0xFF111827), Color(0xFF2563EB))),
    SearchMoodCardData("acoustic", "Akustik", "Acoustic", "Acoustic Chill Covers Songs", listOf(Color(0xFF0C1F38), Color(0xFF2B6CB0)))
)

private fun SearchFilter.localizedLabel(strings: AppStrings): String = when (this) {
    SearchFilter.ALL -> strings.filterAll
    SearchFilter.SONGS -> strings.filterSongs
    SearchFilter.VIDEOS -> strings.filterVideos
    SearchFilter.ALBUMS -> strings.filterAlbums
    SearchFilter.ARTISTS -> strings.filterArtists
    SearchFilter.PLAYLISTS -> strings.filterPlaylists
}

@Composable
fun SearchScreen(
    searchState: SearchUiState,
    playbackState: PlaybackUiState,
    language: AppLanguage,
    favoriteIds: Set<String>,
    downloadStates: Map<String, DownloadItemState>,
    bottomPadding: PaddingValues,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onSubmitSearch: (String?) -> Unit,
    onLoadMore: () -> Unit,
    onRemoveRecent: (String) -> Unit,
    onOpenBrowseItem: (SearchBrowseItem) -> Unit,
    onCloseBrowseDetail: () -> Unit,
    onToggleAlbumViewMode: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onCancelDownload: (Track) -> Unit,
    onDeleteDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val activeDetail = searchState.activeBrowseDetail
    if (activeDetail != null) {
        BackHandler { onCloseBrowseDetail() }
        BrowseDetailView(
            detail = activeDetail,
            isLoading = searchState.isLoadingBrowseDetail,
            playbackState = playbackState,
            favoriteIds = favoriteIds,
            downloadStates = downloadStates,
            bottomPadding = bottomPadding,
            onBack = onCloseBrowseDetail,
            onPlayTrack = onPlayTrack,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onDownloadTrack = onDownloadTrack,
            onCancelDownload = onCancelDownload,
            onDeleteDownload = onDeleteDownload,
            onAddToPlaylist = onAddToPlaylist,
            onToggleFavorite = onToggleFavorite
        )
        return
    }

    // System Back behavior mirrors the search bar back arrow cleanly
    BackHandler(enabled = !searchState.isEditing) {
        onEnterEditMode()
    }

    BackHandler(
        enabled = searchState.isEditing && (searchState.hasResults || searchState.query.isNotEmpty())
    ) {
        if (searchState.hasResults && searchState.query.isNotBlank()) {
            onExitEditMode()
        } else {
            onQueryChange("")
        }
    }

    if (searchState.isEditing) {
        SearchInputView(
            searchState = searchState,
            playbackState = playbackState,
            language = language,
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
            onCancelDownload = onCancelDownload,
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
            },
            onSelectFilter = onSelectFilter,
            onLoadMore = onLoadMore,
            onOpenBrowseItem = onOpenBrowseItem,
            onToggleAlbumViewMode = onToggleAlbumViewMode,
            onPlayTrack = onPlayTrack,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onDownloadTrack = onDownloadTrack,
            onCancelDownload = onCancelDownload,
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
    language: AppLanguage,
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
    onCancelDownload: (Track) -> Unit,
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
                        if (searchState.hasResults && searchState.query.isNotBlank()) {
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
            // Search History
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

            // Mood & Genre Category Cards when search input is empty
            if (searchState.query.isBlank()) {
                item(key = "moods_hdr") {
                    Text(
                        text = strings.browseMoods,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                val moodRows = SEARCH_MOOD_CARDS.chunked(2)
                itemsIndexed(moodRows, key = { idx, _ -> "mood_row_$idx" }) { _, rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { card ->
                            Surface(
                                onClick = {
                                    focusManager.clearFocus()
                                    onSubmitSearch(card.query)
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.linearGradient(card.colors))
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = card.label(language),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                item(key = "moods_gap") { Spacer(modifier = Modifier.height(14.dp)) }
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
                        onCancelDownload = { onCancelDownload(track) },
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
    onLoadMore: () -> Unit,
    onOpenBrowseItem: (SearchBrowseItem) -> Unit,
    onToggleAlbumViewMode: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onCancelDownload: (Track) -> Unit,
    onDeleteDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val strings = LocalStrings.current
    val grouped = searchState.groupedResult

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

        // All 6 Filter Pills: All, Songs, Videos, Albums, Artists, Playlists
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

            searchState.error != null && grouped.isEmpty -> {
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
                val listState = rememberLazyListState()
                val shouldLoadMore by remember(listState, searchState.canLoadMore, searchState.isLoadingMore) {
                    derivedStateOf {
                        if (!searchState.canLoadMore || searchState.isLoadingMore) return@derivedStateOf false
                        val layoutInfo = listState.layoutInfo
                        val total = layoutInfo.totalItemsCount
                        val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        total > 0 && lastVisible >= total - 5
                    }
                }
                LaunchedEffect(shouldLoadMore) {
                    if (shouldLoadMore) {
                        onLoadMore()
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 10.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 24.dp
                    )
                ) {
                    // 1. Top Result
                    grouped.topResult?.let { top ->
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

                    // 2. Songs / Videos Section
                    if (grouped.songs.isNotEmpty()) {
                        item(key = "songs_hdr") {
                            Text(
                                text = if (searchState.selectedFilter == SearchFilter.VIDEOS) strings.filterVideos else strings.filterSongs,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp)
                            )
                        }

                        itemsIndexed(grouped.songs, key = { _, t -> "res_${t.id}" }) { idx, track ->
                            TrackRow(
                                track = track,
                                isCurrent = playbackState.currentTrack?.id == track.id,
                                isPlaying = playbackState.isPlaying,
                                isFavorite = track.id in favoriteIds,
                                downloadState = downloadStates[track.id],
                                showDivider = idx < grouped.songs.lastIndex,
                                onClick = { onPlayTrack(track, emptyList()) },
                                onPlayNext = { onPlayNext(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onDownload = { onDownloadTrack(track) },
                                onCancelDownload = { onCancelDownload(track) },
                                onDeleteDownload = { onDeleteDownload(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onToggleFavorite = { onToggleFavorite(track) }
                            )
                        }
                    }

                    // 3. Albums Section (with List / Grid Toggle!)
                    if (grouped.albums.isNotEmpty()) {
                        item(key = "albums_hdr") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 20.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.filterAlbums,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                IconButton(onClick = onToggleAlbumViewMode) {
                                    Icon(
                                        imageVector = if (searchState.albumGridMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                                        contentDescription = if (searchState.albumGridMode) strings.viewList else strings.viewGrid,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (searchState.albumGridMode) {
                            val albumRows = grouped.albums.chunked(2)
                            itemsIndexed(albumRows, key = { idx, _ -> "alb_grid_$idx" }) { _, rowAlbums ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowAlbums.forEach { album ->
                                        AlbumGridCard(
                                            item = album,
                                            onClick = { onOpenBrowseItem(album) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowAlbums.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(grouped.albums, key = { _, a -> "alb_${a.browseId}" }) { idx, album ->
                                BrowseItemRow(
                                    item = album,
                                    showDivider = idx < grouped.albums.lastIndex,
                                    onClick = { onOpenBrowseItem(album) }
                                )
                            }
                        }
                    }

                    // 4. Artists Section
                    if (grouped.artists.isNotEmpty()) {
                        item(key = "artists_hdr") {
                            Text(
                                text = strings.filterArtists,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp)
                            )
                        }
                        itemsIndexed(grouped.artists, key = { _, a -> "art_${a.browseId}" }) { idx, artist ->
                            BrowseItemRow(
                                item = artist,
                                showDivider = idx < grouped.artists.lastIndex,
                                onClick = { onOpenBrowseItem(artist) }
                            )
                        }
                    }

                    // 5. Playlists Section
                    if (grouped.playlists.isNotEmpty()) {
                        item(key = "playlists_hdr") {
                            Text(
                                text = strings.filterPlaylists,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp)
                            )
                        }
                        itemsIndexed(grouped.playlists, key = { _, p -> "pl_${p.browseId}" }) { idx, playlist ->
                            BrowseItemRow(
                                item = playlist,
                                showDivider = idx < grouped.playlists.lastIndex,
                                onClick = { onOpenBrowseItem(playlist) }
                            )
                        }
                    }

                    if (searchState.isLoadingMore) {
                        item(key = "load_more_spinner") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.4.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseItemRow(
    item: SearchBrowseItem,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val isArtist = item.type == BrowseItemType.ARTIST
    val fallbackIcon = when (item.type) {
        BrowseItemType.ARTIST -> Icons.Rounded.Person
        BrowseItemType.ALBUM -> Icons.Rounded.Album
        BrowseItemType.PLAYLIST -> Icons.AutoMirrored.Rounded.QueueMusic
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(if (isArtist) CircleShape else RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (item.bestArtworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.bestArtworkUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 80.dp, end = 16.dp),
                thickness = 0.6.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

@Composable
private fun AlbumGridCard(
    item: SearchBrowseItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (item.bestArtworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.bestArtworkUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BrowseDetailView(
    detail: BrowseDetailResult,
    isLoading: Boolean,
    playbackState: PlaybackUiState,
    favoriteIds: Set<String>,
    downloadStates: Map<String, DownloadItemState>,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onCancelDownload: (Track) -> Unit,
    onDeleteDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val strings = LocalStrings.current
    val item = detail.item
    val isArtist = item.type == BrowseItemType.ARTIST
    val tracks = detail.tracks

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp)
        ) {
            item(key = "detail_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .clip(if (isArtist) CircleShape else RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.bestArtworkUrl.isNotBlank()) {
                            AsyncImage(
                                model = item.bestArtworkUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = if (isArtist) Icons.Rounded.Person else Icons.Rounded.Album,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (detail.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = detail.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (tracks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onPlayTrack(tracks.first(), tracks) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.playAll)
                            }
                            OutlinedButton(
                                onClick = {
                                    val shuffled = tracks.shuffled()
                                    onPlayTrack(shuffled.first(), shuffled)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.shuffle)
                            }
                        }
                    }
                }
            }

            when {
                isLoading -> {
                    item(key = "detail_loading") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.loadingCollection,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                tracks.isEmpty() -> {
                    item(key = "detail_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.emptyCollection,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                else -> {
                    itemsIndexed(tracks, key = { idx, t -> "det_${t.id}_$idx" }) { idx, track ->
                        TrackRow(
                            track = track,
                            isCurrent = playbackState.currentTrack?.id == track.id,
                            isPlaying = playbackState.isPlaying,
                            isFavorite = track.id in favoriteIds,
                            downloadState = downloadStates[track.id],
                            showDivider = idx < tracks.lastIndex,
                            onClick = { onPlayTrack(track, tracks) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onDownload = { onDownloadTrack(track) },
                            onCancelDownload = { onCancelDownload(track) },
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
