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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.auramusic.app.data.download.DownloadItemState
import com.auramusic.app.data.download.TrackDownloadManager
import com.auramusic.app.data.model.Track
import com.auramusic.app.player.PlaybackUiState
import com.auramusic.app.ui.LibraryUiState
import com.auramusic.app.ui.components.TrackRow
import com.auramusic.app.ui.i18n.AppStrings
import com.auramusic.app.ui.i18n.LocalStrings

enum class LibrarySection {
    ALL,
    LIKED,
    DOWNLOADED,
    PLAYLISTS,
    TOP_50,
    ALBUMS,
    ARTISTS,
    RECENT
}

private fun LibrarySection.localizedLabel(s: AppStrings): String = when (this) {
    LibrarySection.ALL -> s.tabAll
    LibrarySection.LIKED -> s.liked
    LibrarySection.DOWNLOADED -> s.downloaded
    LibrarySection.PLAYLISTS -> s.playlists
    LibrarySection.TOP_50 -> s.myTop50
    LibrarySection.ALBUMS -> s.albums
    LibrarySection.ARTISTS -> s.artists
    LibrarySection.RECENT -> s.recent
}

@Composable
fun LibraryScreen(
    libraryState: LibraryUiState,
    playbackState: PlaybackUiState,
    favoriteIds: Set<String>,
    downloadStates: Map<String, DownloadItemState>,
    initialSection: LibrarySection?,
    bottomPadding: PaddingValues,
    onConsumeInitialSection: () -> Unit,
    onOpenSettings: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onCancelDownload: (Track) -> Unit,
    onDeleteDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val strings = LocalStrings.current
    var activeSection by rememberSaveable { mutableStateOf(LibrarySection.ALL) }
    var selectedGroupKey by rememberSaveable { mutableStateOf<String?>(null) }
    var albumGridMode by rememberSaveable { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialSection) {
        if (initialSection != null) {
            activeSection = initialSection
            selectedGroupKey = null
            onConsumeInitialSection()
        }
    }

    BackHandler(enabled = selectedGroupKey != null || activeSection != LibrarySection.ALL) {
        if (selectedGroupKey != null) {
            selectedGroupKey = null
        } else {
            activeSection = LibrarySection.ALL
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Fresh XiviX Library Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (selectedGroupKey != null) {
                    IconButton(onClick = { selectedGroupKey = null }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = selectedGroupKey ?: strings.libraryTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activeSection == LibrarySection.ALBUMS && selectedGroupKey == null) {
                    IconButton(onClick = { albumGridMode = !albumGridMode }) {
                        Icon(
                            imageVector = if (albumGridMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = if (albumGridMode) strings.viewList else strings.viewGrid,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = { showCreatePlaylistDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = strings.createPlaylist,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = strings.settingsTitle,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Clean Horizontal Category Pills (when not drilled into a specific album/artist/playlist)
        if (selectedGroupKey == null) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LibrarySection.entries, key = { it.name }) { section ->
                    val selected = activeSection == section
                    Surface(
                        onClick = { activeSection = section },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (!selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                    ) {
                        Text(
                            text = section.localizedLabel(strings),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        when {
            activeSection == LibrarySection.ALL && selectedGroupKey == null -> {
                LibraryOverviewContent(
                    libraryState = libraryState,
                    playbackState = playbackState,
                    favoriteIds = favoriteIds,
                    downloadStates = downloadStates,
                    bottomPadding = bottomPadding,
                    onSelectSection = { activeSection = it },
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

            selectedGroupKey == null && activeSection in listOf(
                LibrarySection.PLAYLISTS,
                LibrarySection.ALBUMS,
                LibrarySection.ARTISTS
            ) -> {
                GroupedDirectoryList(
                    section = activeSection,
                    libraryState = libraryState,
                    albumGridMode = albumGridMode,
                    bottomPadding = bottomPadding,
                    onSelectGroup = { selectedGroupKey = it },
                    onDeletePlaylist = onDeletePlaylist
                )
            }

            else -> {
                val tracks: List<Track> = when (activeSection) {
                    LibrarySection.LIKED -> libraryState.favorites
                    LibrarySection.DOWNLOADED -> libraryState.downloaded.map { it.track }
                    LibrarySection.TOP_50 -> libraryState.top50Tracks
                    LibrarySection.RECENT -> libraryState.recentTracks
                    LibrarySection.ALBUMS -> libraryState.albumsMap[selectedGroupKey].orEmpty()
                    LibrarySection.ARTISTS -> libraryState.artistsMap[selectedGroupKey].orEmpty()
                    LibrarySection.PLAYLISTS -> libraryState.playlists.firstOrNull { it.id == selectedGroupKey }?.tracks.orEmpty()
                    LibrarySection.ALL -> libraryState.allKnownTracks
                }

                if (activeSection == LibrarySection.DOWNLOADED && libraryState.downloaded.isNotEmpty()) {
                    val totalBytes = libraryState.downloaded.sumOf { it.fileSizeBytes }
                    Text(
                        text = strings.offlineSummary(libraryState.downloaded.size, TrackDownloadManager.formatBytes(totalBytes)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                if (tracks.isEmpty()) {
                    val emptyMsg = when (activeSection) {
                        LibrarySection.LIKED -> strings.emptyLiked
                        LibrarySection.DOWNLOADED -> strings.emptyDownloaded
                        LibrarySection.PLAYLISTS -> strings.emptyPlaylists
                        else -> strings.emptyGeneric
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emptyMsg,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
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

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp)
                    ) {
                        itemsIndexed(tracks, key = { idx, t -> "${activeSection.name}_${t.id}_$idx" }) { idx, track ->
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

    if (showCreatePlaylistDialog) {
        var nameInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text(strings.createPlaylistTitle) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = { Text(strings.playlistNameHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInput.isNotBlank()) {
                            onCreatePlaylist(nameInput)
                            showCreatePlaylistDialog = false
                        }
                    }
                ) { Text(strings.create) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun LibraryOverviewContent(
    libraryState: LibraryUiState,
    playbackState: PlaybackUiState,
    favoriteIds: Set<String>,
    downloadStates: Map<String, DownloadItemState>,
    bottomPadding: PaddingValues,
    onSelectSection: (LibrarySection) -> Unit,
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
    val totalOfflineBytes = remember(libraryState.downloaded) {
        libraryState.downloaded.sumOf { it.fileSizeBytes }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        )
    ) {
        // Architectural Midnight-Blue Collection Cards (completely original, zero clover badges)
        item(key = "collections_grid") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CollectionCard(
                        title = strings.liked,
                        subtitle = strings.songsCount(libraryState.favorites.size),
                        icon = Icons.Rounded.Favorite,
                        accent = listOf(Color(0xFF1D4ED8), Color(0xFF60A5FA)),
                        onClick = { onSelectSection(LibrarySection.LIKED) },
                        modifier = Modifier.weight(1f)
                    )
                    CollectionCard(
                        title = strings.downloaded,
                        subtitle = if (libraryState.downloaded.isEmpty()) {
                            strings.songsCount(0)
                        } else {
                            "${libraryState.downloaded.size} • ${TrackDownloadManager.formatBytes(totalOfflineBytes)}"
                        },
                        icon = Icons.Rounded.Download,
                        accent = listOf(Color(0xFF0E2954), Color(0xFF3B82F6)),
                        onClick = { onSelectSection(LibrarySection.DOWNLOADED) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CollectionCard(
                        title = strings.playlists,
                        subtitle = "${libraryState.playlists.size}",
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        accent = listOf(Color(0xFF132A52), Color(0xFF38BDF8)),
                        onClick = { onSelectSection(LibrarySection.PLAYLISTS) },
                        modifier = Modifier.weight(1f)
                    )
                    CollectionCard(
                        title = strings.myTop50,
                        subtitle = strings.songsCount(libraryState.top50Tracks.size),
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        accent = listOf(Color(0xFF172554), Color(0xFF818CF8)),
                        onClick = { onSelectSection(LibrarySection.TOP_50) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick directory rows: Albums & Artists
        item(key = "quick_dirs") {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                DirectorySummaryRow(
                    icon = Icons.Rounded.Album,
                    title = strings.albums,
                    countText = "${libraryState.albumsMap.size}",
                    onClick = { onSelectSection(LibrarySection.ALBUMS) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                DirectorySummaryRow(
                    icon = Icons.Rounded.Person,
                    title = strings.artists,
                    countText = "${libraryState.artistsMap.size}",
                    onClick = { onSelectSection(LibrarySection.ARTISTS) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                DirectorySummaryRow(
                    icon = Icons.Rounded.History,
                    title = strings.recent,
                    countText = "${libraryState.recentTracks.size}",
                    onClick = { onSelectSection(LibrarySection.RECENT) }
                )
            }
        }

        // Recent Tracks inline right below for quick access
        if (libraryState.recentTracks.isNotEmpty()) {
            item(key = "recent_hdr") {
                Text(
                    text = strings.recent,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 6.dp)
                )
            }
            val recentPreview = libraryState.recentTracks.take(10)
            itemsIndexed(recentPreview, key = { _, t -> "ov_rec_${t.id}" }) { idx, track ->
                TrackRow(
                    track = track,
                    isCurrent = playbackState.currentTrack?.id == track.id,
                    isPlaying = playbackState.isPlaying,
                    isFavorite = track.id in favoriteIds,
                    downloadState = downloadStates[track.id],
                    showDivider = idx < recentPreview.lastIndex,
                    onClick = { onPlayTrack(track, libraryState.recentTracks) },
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

@Composable
private fun CollectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.height(92.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(accent)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DirectorySummaryRow(
    icon: ImageVector,
    title: String,
    countText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = countText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GroupedDirectoryList(
    section: LibrarySection,
    libraryState: LibraryUiState,
    albumGridMode: Boolean,
    bottomPadding: PaddingValues,
    onSelectGroup: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    val strings = LocalStrings.current

    if (section == LibrarySection.PLAYLISTS) {
        if (libraryState.playlists.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                Text(strings.emptyPlaylists, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return
        }
        LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp)) {
            itemsIndexed(libraryState.playlists, key = { _, p -> p.id }) { idx, pl ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectGroup(pl.id) }
                        .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val cover = pl.tracks.firstOrNull()?.bestArtworkUrl
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cover != null) {
                            AsyncImage(model = cover, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(strings.songsCount(pl.tracks.size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (idx < libraryState.playlists.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(start = 78.dp, end = 16.dp), thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
        return
    }

    val entries = (if (section == LibrarySection.ALBUMS) libraryState.albumsMap else libraryState.artistsMap)
        .entries.sortedByDescending { it.value.size }

    if (entries.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
            Text(strings.emptyGeneric, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    if (section == LibrarySection.ALBUMS && albumGridMode) {
        val rows = entries.chunked(2)
        LazyColumn(contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding.calculateBottomPadding() + 24.dp)) {
            itemsIndexed(rows, key = { idx, _ -> "lib_alb_grid_$idx" }) { _, rowEntries ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowEntries.forEach { (name, list) ->
                        Surface(
                            onClick = { onSelectGroup(name) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                AsyncImage(
                                    model = list.first().bestArtworkUrl,
                                    contentDescription = name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.songsCount(list.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (rowEntries.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }

    LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp)) {
        itemsIndexed(entries, key = { _, e -> e.key }) { idx, (name, list) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectGroup(name) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = list.first().bestArtworkUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(if (section == LibrarySection.ARTISTS) CircleShape else RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(strings.songsCount(list.size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (idx < entries.lastIndex) {
                HorizontalDivider(modifier = Modifier.padding(start = 78.dp, end = 16.dp), thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}
