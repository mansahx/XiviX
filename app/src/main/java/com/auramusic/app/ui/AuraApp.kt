package com.auramusic.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.auramusic.app.data.download.DownloadItemState
import com.auramusic.app.data.model.PlaybackErrorCode
import com.auramusic.app.data.model.Track
import com.auramusic.app.ui.components.MiniPlayerBar
import com.auramusic.app.ui.i18n.LocalStrings
import com.auramusic.app.ui.screens.HomeScreen
import com.auramusic.app.ui.screens.LibraryScreen
import com.auramusic.app.ui.screens.LibrarySection
import com.auramusic.app.ui.screens.NowPlayingSheet
import com.auramusic.app.ui.screens.QueueBottomSheet
import com.auramusic.app.ui.screens.SearchScreen
import com.auramusic.app.ui.screens.SettingsScreen
import com.auramusic.app.ui.theme.AuraMusicTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraApp(viewModel: AuraViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val albumPalette by viewModel.albumPalette.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val favoriteIds = remember(libraryState.favorites) {
        libraryState.favorites.map { it.id }.toSet()
    }
    val downloadedBytes = remember(libraryState.downloaded) {
        libraryState.downloaded.sumOf { it.fileSizeBytes }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var pendingLibrarySection by remember { mutableStateOf<LibrarySection?>(null) }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showQueueSheet by rememberSaveable { mutableStateOf(false) }
    var trackForPlaylistPicker by remember { mutableStateOf<Track?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    BackHandler(enabled = showNowPlaying && !showSettings) {
        showNowPlaying = false
    }

    AuraMusicTheme(
        albumPalette = albumPalette,
        dynamicAlbumThemeEnabled = settings.dynamicAlbumTheme,
        language = settings.language
    ) {
        val strings = LocalStrings.current

        LaunchedEffect(playbackState.errorCode, strings) {
            playbackState.errorCode?.let { code ->
                val localizedMsg = when (code) {
                    PlaybackErrorCode.STREAM_BLOCKED_403 -> strings.errStreamBlocked
                    PlaybackErrorCode.STREAM_RESOLVE_FAILED -> strings.errStreamLoadFailed
                    PlaybackErrorCode.GENERIC -> strings.errPlaybackFailed
                }
                snackbarHostState.showSnackbar(localizedMsg)
                viewModel.playerController.clearError()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xF506080D))
                            .navigationBarsPadding()
                    ) {
                        val currentTrack = playbackState.currentTrack
                        AnimatedVisibility(
                            visible = currentTrack != null && !showNowPlaying,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut()
                        ) {
                            if (currentTrack != null) {
                                MiniPlayerBar(
                                    playbackState = playbackState,
                                    progressFlow = viewModel.playbackProgress,
                                    isFavorite = currentTrack.id in favoriteIds,
                                    onOpenNowPlaying = { showNowPlaying = true },
                                    onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                                    onToggleFavorite = { viewModel.toggleFavorite(currentTrack) }
                                )
                            }
                        }

                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // Minimalist Jet-Black & Sapphire Bottom Bar (inspired by Image 2)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            XivixNavItem(
                                label = strings.navHome,
                                icon = Icons.Rounded.Home,
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                modifier = Modifier.weight(1f)
                            )
                            XivixNavItem(
                                label = strings.navSearch,
                                icon = Icons.Rounded.Search,
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                modifier = Modifier.weight(1f)
                            )
                            XivixNavItem(
                                label = strings.navLibrary,
                                icon = Icons.Rounded.LibraryMusic,
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    when (selectedTab) {
                        0 -> HomeScreen(
                            homeState = homeState,
                            libraryState = libraryState,
                            playbackState = playbackState,
                            language = settings.language,
                            favoriteIds = favoriteIds,
                            downloadStates = downloadStates,
                            bottomPadding = innerPadding,
                            onSelectMood = viewModel::selectMood,
                            onRefresh = viewModel::refreshHome,
                            onOpenSettings = { showSettings = true },
                            onOpenLibraryLiked = {
                                pendingLibrarySection = LibrarySection.LIKED
                                selectedTab = 2
                            },
                            onOpenLibraryDownloaded = {
                                pendingLibrarySection = LibrarySection.DOWNLOADED
                                selectedTab = 2
                            },
                            onPlayTrack = viewModel::playTrack,
                            onPlayNext = viewModel::playNext,
                            onAddToQueue = viewModel::addToQueue,
                            onDownloadTrack = viewModel::downloadTrack,
                            onCancelDownload = viewModel::cancelDownload,
                            onDeleteDownload = viewModel::deleteDownload,
                            onAddToPlaylist = { trackForPlaylistPicker = it },
                            onToggleFavorite = viewModel::toggleFavorite
                        )

                        1 -> SearchScreen(
                            searchState = searchState,
                            playbackState = playbackState,
                            language = settings.language,
                            favoriteIds = favoriteIds,
                            downloadStates = downloadStates,
                            bottomPadding = innerPadding,
                            onEnterEditMode = viewModel::enterSearchEditMode,
                            onExitEditMode = viewModel::exitSearchEditMode,
                            onQueryChange = viewModel::updateSearchQuery,
                            onSelectFilter = viewModel::selectSearchFilter,
                            onSubmitSearch = { q -> viewModel.submitSearch(q) },
                            onLoadMore = viewModel::loadMoreSearchResults,
                            onRemoveRecent = viewModel::removeRecentSearch,
                            onOpenBrowseItem = viewModel::openBrowseItem,
                            onCloseBrowseDetail = viewModel::closeBrowseDetail,
                            onToggleAlbumViewMode = viewModel::toggleAlbumViewMode,
                            onPlayTrack = viewModel::playTrack,
                            onPlayNext = viewModel::playNext,
                            onAddToQueue = viewModel::addToQueue,
                            onDownloadTrack = viewModel::downloadTrack,
                            onCancelDownload = viewModel::cancelDownload,
                            onDeleteDownload = viewModel::deleteDownload,
                            onAddToPlaylist = { trackForPlaylistPicker = it },
                            onToggleFavorite = viewModel::toggleFavorite
                        )

                        2 -> LibraryScreen(
                            libraryState = libraryState,
                            playbackState = playbackState,
                            favoriteIds = favoriteIds,
                            downloadStates = downloadStates,
                            initialSection = pendingLibrarySection,
                            bottomPadding = innerPadding,
                            onConsumeInitialSection = { pendingLibrarySection = null },
                            onOpenSettings = { showSettings = true },
                            onPlayTrack = viewModel::playTrack,
                            onPlayNext = viewModel::playNext,
                            onAddToQueue = viewModel::addToQueue,
                            onDownloadTrack = viewModel::downloadTrack,
                            onCancelDownload = viewModel::cancelDownload,
                            onDeleteDownload = viewModel::deleteDownload,
                            onAddToPlaylist = { trackForPlaylistPicker = it },
                            onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onToggleFavorite = viewModel::toggleFavorite
                        )
                    }
                }
            }

            // Full-Screen Cinematic Now Playing Overlay
            AnimatedVisibility(
                visible = showNowPlaying && playbackState.currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                val currentTrack = playbackState.currentTrack
                if (currentTrack != null) {
                    val dlState = downloadStates[currentTrack.id]
                    NowPlayingSheet(
                        playbackState = playbackState,
                        progressFlow = viewModel.playbackProgress,
                        lyricsState = lyricsState,
                        isFavorite = currentTrack.id in favoriteIds,
                        downloadState = dlState,
                        fullBleedEnabled = settings.fullBleedPlayer,
                        onDismiss = { showNowPlaying = false },
                        onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                        onSkipNext = { viewModel.playerController.skipNext() },
                        onSkipPrevious = { viewModel.playerController.skipPrevious() },
                        onSeekTo = { viewModel.playerController.seekTo(it) },
                        onToggleShuffle = { viewModel.playerController.toggleShuffle() },
                        onCycleRepeat = { viewModel.playerController.cycleRepeatMode() },
                        onToggleFavorite = { viewModel.toggleFavorite(currentTrack) },
                        onDownloadClick = {
                            when (dlState) {
                                is DownloadItemState.Downloaded -> viewModel.deleteDownload(currentTrack)
                                is DownloadItemState.Downloading -> viewModel.cancelDownload(currentTrack)
                                else -> viewModel.downloadTrack(currentTrack)
                            }
                        },
                        onAddToPlaylist = { trackForPlaylistPicker = currentTrack },
                        onOpenQueue = { showQueueSheet = true }
                    )
                }
            }

            // Dedicated Settings Overlay
            AnimatedVisibility(
                visible = showSettings,
                enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
            ) {
                SettingsScreen(
                    settings = settings,
                    downloadedCount = libraryState.downloaded.size,
                    downloadedTotalBytes = downloadedBytes,
                    onBack = { showSettings = false },
                    onSelectLanguage = viewModel::setLanguage,
                    onToggleDynamicTheme = viewModel::setDynamicAlbumTheme,
                    onToggleFullBleed = viewModel::setFullBleedPlayer,
                    onToggleAutoRadio = viewModel::setAutoPlayRadio,
                    onClearDownloads = viewModel::clearAllDownloads,
                    onClearSearchHistory = viewModel::clearSearchHistory
                )
            }

            if (showQueueSheet) {
                QueueBottomSheet(
                    playbackState = playbackState,
                    onDismiss = { showQueueSheet = false },
                    onSelectIndex = { idx -> viewModel.playerController.playQueueIndex(idx) },
                    onRemoveIndex = { idx -> viewModel.playerController.removeFromQueue(idx) },
                    onMoveItem = { from, to -> viewModel.playerController.moveQueueItem(from, to) },
                    onClearUpcoming = { viewModel.playerController.clearUpcomingQueue() }
                )
            }

            // Add-to-Playlist Modal Bottom Sheet
            trackForPlaylistPicker?.let { targetTrack ->
                var newName by remember { mutableStateOf("") }
                ModalBottomSheet(
                    onDismissRequest = { trackForPlaylistPicker = null },
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 28.dp)
                    ) {
                        Text(
                            text = strings.addToPlaylist,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                placeholder = { Text(strings.newPlaylistHint) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (newName.isNotBlank()) {
                                        viewModel.createPlaylist(newName, initialTrack = targetTrack)
                                        trackForPlaylistPicker = null
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }

                        if (libraryState.playlists.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            LazyColumn {
                                itemsIndexed(libraryState.playlists, key = { _, p -> p.id }) { idx, playlist ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.addTrackToPlaylist(playlist.id, targetTrack)
                                                trackForPlaylistPicker = null
                                            }
                                            .padding(vertical = 12.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.QueueMusic,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${playlist.tracks.size}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (idx < libraryState.playlists.lastIndex) {
                                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun XivixNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(23.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
