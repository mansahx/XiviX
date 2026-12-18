package com.auramusic.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.auramusic.app.AuraMusicApplication
import com.auramusic.app.data.download.DownloadItemState
import com.auramusic.app.data.download.DownloadOutcome
import com.auramusic.app.data.model.BrowseDetailResult
import com.auramusic.app.data.model.DownloadedTrack
import com.auramusic.app.data.model.GroupedSearchResult
import com.auramusic.app.data.model.LocalPlaylist
import com.auramusic.app.data.model.PlayStat
import com.auramusic.app.data.model.PlaybackProgress
import com.auramusic.app.data.model.SearchBrowseItem
import com.auramusic.app.data.model.SearchFilter
import com.auramusic.app.data.model.Track
import com.auramusic.app.data.network.LyricsClient
import com.auramusic.app.data.network.TrackLyrics
import com.auramusic.app.data.network.YouTubeMusicClient
import com.auramusic.app.player.MusicPlayerController
import com.auramusic.app.player.PlaybackUiState
import com.auramusic.app.ui.i18n.AppLanguage
import com.auramusic.app.ui.i18n.stringsFor
import com.auramusic.app.ui.theme.AlbumColorExtractor
import com.auramusic.app.ui.theme.AlbumPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class MoodCategory(
    val id: String,
    val labelId: String,
    val labelEn: String,
    val query: String
) {
    fun label(lang: AppLanguage): String = if (lang == AppLanguage.INDONESIAN) labelId else labelEn
}

data class HomeUiState(
    val moods: List<MoodCategory> = DEFAULT_MOODS,
    val selectedMood: MoodCategory = DEFAULT_MOODS.first(),
    val featuredTracks: List<Track> = emptyList(),
    val tracks: List<Track> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
) {
    companion object {
        val DEFAULT_MOODS = listOf(
            MoodCategory("trending", "Trending", "Trending", "Top Music Hits Official Audio"),
            MoodCategory("indonesia", "Indonesia", "Indonesia", "Lagu Indonesia Populer Hits"),
            MoodCategory("pop", "Pop", "Pop", "Global Pop Hits Songs"),
            MoodCategory("lofi", "Lo-Fi", "Lo-Fi", "Lofi Hip Hop Chill Beats"),
            MoodCategory("chill", "Santai", "Chill", "Chill R&B Indie Vibes Songs"),
            MoodCategory("rock", "Rock", "Rock", "Alternative Rock Classics Hits"),
            MoodCategory("anime", "Anime", "Anime", "Anime OST Opening Songs"),
            MoodCategory("jazz", "Jazz", "Jazz", "Smooth Jazz Coffee Music")
        )
    }
}

data class SearchUiState(
    val query: String = "",
    val isEditing: Boolean = true,
    val selectedFilter: SearchFilter = SearchFilter.ALL,
    val groupedResult: GroupedSearchResult = GroupedSearchResult(),
    val albumGridMode: Boolean = false,
    val activeBrowseDetail: BrowseDetailResult? = null,
    val isLoadingBrowseDetail: Boolean = false,
    val suggestions: List<String> = emptyList(),
    val recommendedTracks: List<Track> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    val isLoadingSuggestions: Boolean = false,
    val error: String? = null
) {
    val hasResults: Boolean
        get() = !groupedResult.isEmpty
}

data class LibraryUiState(
    val favorites: List<Track> = emptyList(),
    val downloaded: List<DownloadedTrack> = emptyList(),
    val recentTracks: List<Track> = emptyList(),
    val playlists: List<LocalPlaylist> = emptyList(),
    val playStats: List<PlayStat> = emptyList()
) {
    val allKnownTracks: List<Track>
        get() = (favorites + downloaded.map { it.track } + recentTracks + playlists.flatMap { it.tracks })
            .distinctBy { it.id }

    val albumsMap: Map<String, List<Track>>
        get() = allKnownTracks
            .filter { !it.album.isNullOrBlank() }
            .groupBy { it.album!!.trim() }
            .ifEmpty {
                allKnownTracks.groupBy { "${it.artist} — Singles" }
            }

    val artistsMap: Map<String, List<Track>>
        get() = allKnownTracks.groupBy { it.artist.trim().ifBlank { "Unknown Artist" } }

    val top50Tracks: List<Track>
        get() = playStats.take(50).map { it.track }
}

data class LyricsUiState(
    val trackId: String? = null,
    val lyrics: TrackLyrics = TrackLyrics(),
    val isLoading: Boolean = false
)

data class AppSettingsState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val dynamicAlbumTheme: Boolean = false,
    val fullBleedPlayer: Boolean = true,
    val autoPlayRadio: Boolean = true
)

class AuraViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AuraMusicApplication
    private val store = app.libraryStore
    val downloadManager = app.downloadManager

    val playerController = MusicPlayerController(
        context = application,
        onTrackStarted = { track -> recordTrackPlay(track) }
    )

    val playbackState: StateFlow<PlaybackUiState> = playerController.state
    val playbackProgress: StateFlow<PlaybackProgress> = playerController.progress
    val downloadStates: StateFlow<Map<String, DownloadItemState>> = downloadManager.states

    private val _settings = MutableStateFlow(
        AppSettingsState(
            language = store.getLanguage(),
            dynamicAlbumTheme = store.isDynamicAlbumThemeEnabled(),
            fullBleedPlayer = store.isFullBleedPlayerEnabled(),
            autoPlayRadio = store.isAutoPlayRadioEnabled()
        )
    )
    val settings: StateFlow<AppSettingsState> = _settings.asStateFlow()

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _searchState = MutableStateFlow(
        SearchUiState(recentSearches = store.getRecentSearches())
    )
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _libraryState = MutableStateFlow(
        LibraryUiState(
            favorites = store.getFavorites(),
            downloaded = downloadManager.downloadedTracks.value,
            recentTracks = store.getRecentTracks(),
            playlists = store.getPlaylists(),
            playStats = store.getPlayStats()
        )
    )
    val libraryState: StateFlow<LibraryUiState> = _libraryState.asStateFlow()

    private val _lyricsState = MutableStateFlow(LyricsUiState())
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val _albumPalette = MutableStateFlow<AlbumPalette?>(null)
    val albumPalette: StateFlow<AlbumPalette?> = _albumPalette.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var homeJob: Job? = null
    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var browseJob: Job? = null
    private var suggestJob: Job? = null
    private var lyricsJob: Job? = null
    private var allFilterSongsSeeded: Boolean = false

    private val s get() = stringsFor(_settings.value.language)

    init {
        playerController.connect()
        observeCurrentTrackChanges()
        observeDownloads()
        loadMood(_homeState.value.selectedMood, forceRefresh = false)
    }

    private fun observeDownloads() {
        viewModelScope.launch {
            downloadManager.downloadedTracks.collect { list ->
                _libraryState.update { it.copy(downloaded = list) }
            }
        }
    }

    private fun observeCurrentTrackChanges() {
        viewModelScope.launch {
            playbackState
                .distinctUntilChangedBy { it.currentTrack?.id }
                .collect { state ->
                    val track = state.currentTrack
                    if (track == null) {
                        _albumPalette.value = null
                        _lyricsState.value = LyricsUiState()
                    } else {
                        launch {
                            val extracted = AlbumColorExtractor.extract(getApplication(), track.bestArtworkUrl)
                            if (extracted != null) _albumPalette.value = extracted
                        }
                        loadLyricsFor(track)
                    }
                }
        }
    }

    private fun loadLyricsFor(track: Track) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            _lyricsState.value = LyricsUiState(trackId = track.id, isLoading = true)
            val fetched = LyricsClient.fetchLyrics(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                durationSeconds = track.durationSeconds
            )
            _lyricsState.value = LyricsUiState(trackId = track.id, lyrics = fetched, isLoading = false)
        }
    }

    fun selectMood(mood: MoodCategory) {
        if (_homeState.value.selectedMood.id == mood.id && _homeState.value.tracks.isNotEmpty()) return
        loadMood(mood, forceRefresh = false)
    }

    fun refreshHome() {
        loadMood(_homeState.value.selectedMood, forceRefresh = true)
    }

    private fun loadMood(mood: MoodCategory, forceRefresh: Boolean) {
        homeJob?.cancel()
        homeJob = viewModelScope.launch {
            _homeState.update {
                it.copy(selectedMood = mood, isLoading = true, error = null)
            }
            val result = runCatching {
                YouTubeMusicClient.searchSongs(mood.query, SearchFilter.SONGS, useCache = !forceRefresh)
            }
            result.onSuccess { list ->
                _homeState.update {
                    it.copy(
                        featuredTracks = list.take(6),
                        tracks = list,
                        isLoading = false,
                        error = if (list.isEmpty()) s.noTracksFound else null
                    )
                }
            }.onFailure {
                _homeState.update {
                    it.copy(
                        isLoading = false,
                        error = s.noTracksFound
                    )
                }
            }
        }
    }

    fun enterSearchEditMode() {
        _searchState.update { it.copy(isEditing = true) }
        val q = _searchState.value.query
        if (q.isNotBlank() && _searchState.value.suggestions.isEmpty()) {
            fetchSuggestionsDebounced(q)
        }
    }

    fun exitSearchEditMode() {
        val st = _searchState.value
        if (st.hasResults && st.query.isNotBlank()) {
            _searchState.update { it.copy(isEditing = false) }
        }
    }

    fun updateSearchQuery(query: String) {
        if (query.trim().isEmpty()) {
            suggestJob?.cancel()
            searchJob?.cancel()
            loadMoreJob?.cancel()
            browseJob?.cancel()
            allFilterSongsSeeded = false
            _searchState.update {
                it.copy(
                    query = query,
                    isEditing = true,
                    groupedResult = GroupedSearchResult(),
                    activeBrowseDetail = null,
                    isLoadingBrowseDetail = false,
                    suggestions = emptyList(),
                    recommendedTracks = emptyList(),
                    isSearching = false,
                    isLoadingMore = false,
                    canLoadMore = false,
                    isLoadingSuggestions = false,
                    error = null
                )
            }
        } else {
            _searchState.update { it.copy(query = query, isEditing = true) }
            fetchSuggestionsDebounced(query)
        }
    }

    private fun fetchSuggestionsDebounced(query: String) {
        suggestJob?.cancel()
        suggestJob = viewModelScope.launch {
            delay(220L)
            _searchState.update { it.copy(isLoadingSuggestions = true) }
            val result = YouTubeMusicClient.getSearchSuggestions(query)
            _searchState.update {
                it.copy(
                    suggestions = result.queries,
                    recommendedTracks = result.recommendedTracks,
                    isLoadingSuggestions = false
                )
            }
        }
    }

    fun selectSearchFilter(filter: SearchFilter) {
        if (_searchState.value.selectedFilter == filter) return
        _searchState.update { it.copy(selectedFilter = filter) }
        val q = _searchState.value.query.trim()
        if (q.isNotEmpty()) {
            submitSearch(q, filter)
        }
    }

    fun submitSearch(overrideQuery: String? = null, overrideFilter: SearchFilter? = null) {
        val query = (overrideQuery ?: _searchState.value.query).trim()
        val filter = overrideFilter ?: _searchState.value.selectedFilter
        if (query.isEmpty()) return

        suggestJob?.cancel()
        val updatedRecent = (listOf(query) + _searchState.value.recentSearches.filterNot {
            it.equals(query, ignoreCase = true)
        }).take(15)
        store.saveRecentSearches(updatedRecent)

        searchJob?.cancel()
        loadMoreJob?.cancel()
        browseJob?.cancel()
        allFilterSongsSeeded = false
        searchJob = viewModelScope.launch {
            _searchState.update {
                it.copy(
                    query = query,
                    selectedFilter = filter,
                    isEditing = false,
                    activeBrowseDetail = null,
                    isLoadingBrowseDetail = false,
                    recentSearches = updatedRecent,
                    isSearching = true,
                    isLoadingMore = false,
                    canLoadMore = false,
                    error = null
                )
            }
            runCatching {
                YouTubeMusicClient.searchGrouped(query, filter)
            }.onSuccess { grouped ->
                val canMore = grouped.continuationToken != null ||
                    (filter == SearchFilter.ALL && !grouped.isEmpty)
                _searchState.update {
                    it.copy(
                        groupedResult = grouped,
                        isSearching = false,
                        canLoadMore = canMore,
                        error = if (grouped.isEmpty) s.noSearchResults(query) else null
                    )
                }
            }.onFailure {
                _searchState.update {
                    it.copy(
                        isSearching = false,
                        canLoadMore = false,
                        error = s.errSearchFailed
                    )
                }
            }
        }
    }

    fun loadMoreSearchResults() {
        val current = _searchState.value
        if (current.isSearching || current.isLoadingMore || !current.canLoadMore) return
        val query = current.query.trim()
        if (query.isEmpty()) return

        val token = current.groupedResult.continuationToken
        val filter = current.selectedFilter

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _searchState.update { it.copy(isLoadingMore = true) }
            val nextPage = runCatching {
                when {
                    !token.isNullOrBlank() -> {
                        val effectiveFilter = if (filter == SearchFilter.ALL && allFilterSongsSeeded) {
                            SearchFilter.SONGS
                        } else {
                            filter
                        }
                        YouTubeMusicClient.searchContinuation(token, effectiveFilter)
                    }
                    filter == SearchFilter.ALL && !allFilterSongsSeeded -> {
                        // Unfiltered "All" response has no continuation token, so continue with Songs filter pagination
                        allFilterSongsSeeded = true
                        YouTubeMusicClient.searchGrouped(query, SearchFilter.SONGS)
                    }
                    else -> GroupedSearchResult()
                }
            }.getOrDefault(GroupedSearchResult())

            _searchState.update { st ->
                val merged = st.groupedResult.mergeWith(nextPage)
                st.copy(
                    groupedResult = merged,
                    isLoadingMore = false,
                    canLoadMore = !merged.continuationToken.isNullOrBlank()
                )
            }
        }
    }

    fun openBrowseItem(item: SearchBrowseItem) {
        browseJob?.cancel()
        browseJob = viewModelScope.launch {
            _searchState.update {
                it.copy(
                    activeBrowseDetail = BrowseDetailResult(item = item),
                    isLoadingBrowseDetail = true
                )
            }
            val detail = runCatching {
                YouTubeMusicClient.getBrowseDetails(item)
            }.getOrElse {
                BrowseDetailResult(item = item, tracks = emptyList())
            }
            _searchState.update {
                it.copy(
                    activeBrowseDetail = detail,
                    isLoadingBrowseDetail = false
                )
            }
        }
    }

    fun closeBrowseDetail() {
        browseJob?.cancel()
        _searchState.update {
            it.copy(activeBrowseDetail = null, isLoadingBrowseDetail = false)
        }
    }

    fun toggleAlbumViewMode() {
        _searchState.update { it.copy(albumGridMode = !it.albumGridMode) }
    }

    fun removeRecentSearch(query: String) {
        val updated = _searchState.value.recentSearches.filterNot { it == query }
        store.saveRecentSearches(updated)
        _searchState.update { it.copy(recentSearches = updated) }
    }

    fun clearSearchHistory() {
        store.clearRecentSearches()
        _searchState.update { it.copy(recentSearches = emptyList()) }
        showMessage(s.msgHistoryCleared)
    }

    fun playTrack(track: Track, contextList: List<Track> = emptyList()) {
        val allowRadio = _settings.value.autoPlayRadio && contextList.size <= 1
        playerController.playTrack(track, contextList, autoFetchRadio = allowRadio)
    }

    fun playNext(track: Track) {
        playerController.playNext(track)
        showMessage(s.msgPlayNext(track.title))
    }

    fun addToQueue(track: Track) {
        playerController.addToQueue(track)
        showMessage(s.msgAddedQueue(track.title))
    }

    fun downloadTrack(track: Track) {
        if (downloadManager.isDownloaded(track.id)) {
            showMessage(s.msgAlreadyOffline(track.title))
            return
        }
        showMessage(s.msgDownloading(track.title))
        downloadManager.downloadTrack(track) { outcome ->
            when (outcome) {
                DownloadOutcome.SUCCESS -> showMessage(s.msgDownloadDone(track.title))
                DownloadOutcome.ALREADY_DOWNLOADED -> showMessage(s.msgAlreadyOffline(track.title))
                DownloadOutcome.CANCELLED -> showMessage(s.errDownloadCancelled(track.title))
                DownloadOutcome.INCOMPLETE -> showMessage(s.errDownloadIncomplete)
                DownloadOutcome.FAILED -> showMessage(s.msgDownloadFailed(track.title))
            }
        }
    }

    fun cancelDownload(track: Track) {
        downloadManager.cancelDownload(track.id)
        showMessage(s.errDownloadCancelled(track.title))
    }

    fun deleteDownload(track: Track) {
        downloadManager.deleteDownload(track.id)
        showMessage(s.msgDownloadDeleted(track.title))
    }

    fun clearAllDownloads() {
        downloadManager.clearAllDownloads()
        showMessage(s.msgAllDownloadsCleared)
    }

    fun toggleFavorite(track: Track) {
        val current = _libraryState.value.favorites
        val exists = current.any { it.id == track.id }
        val updated = if (exists) {
            current.filterNot { it.id == track.id }
        } else {
            listOf(track) + current
        }
        store.saveFavorites(updated)
        _libraryState.update { it.copy(favorites = updated) }
        showMessage(if (exists) s.msgLikedRemoved else s.msgLikedAdded)
    }

    fun createPlaylist(name: String, initialTrack: Track? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val newPlaylist = LocalPlaylist(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            tracks = listOfNotNull(initialTrack)
        )
        val updated = listOf(newPlaylist) + _libraryState.value.playlists
        store.savePlaylists(updated)
        _libraryState.update { it.copy(playlists = updated) }
        showMessage(s.msgPlaylistCreated(trimmed))
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        var playlistName = ""
        val updated = _libraryState.value.playlists.map { pl ->
            if (pl.id == playlistId) {
                playlistName = pl.name
                val tracks = if (pl.tracks.any { it.id == track.id }) pl.tracks else pl.tracks + track
                pl.copy(tracks = tracks)
            } else pl
        }
        store.savePlaylists(updated)
        _libraryState.update { it.copy(playlists = updated) }
        if (playlistName.isNotBlank()) {
            showMessage(s.msgAddedToPlaylist(playlistName))
        }
    }

    fun deletePlaylist(playlistId: String) {
        val updated = _libraryState.value.playlists.filterNot { it.id == playlistId }
        store.savePlaylists(updated)
        _libraryState.update { it.copy(playlists = updated) }
        showMessage(s.msgPlaylistDeleted)
    }

    // Settings Actions
    fun setLanguage(language: AppLanguage) {
        if (_settings.value.language == language) return
        store.setLanguage(language)
        _settings.update { it.copy(language = language) }
        showMessage(stringsFor(language).msgLanguageChanged)
    }

    fun setDynamicAlbumTheme(enabled: Boolean) {
        store.setDynamicAlbumThemeEnabled(enabled)
        _settings.update { it.copy(dynamicAlbumTheme = enabled) }
    }

    fun setFullBleedPlayer(enabled: Boolean) {
        store.setFullBleedPlayerEnabled(enabled)
        _settings.update { it.copy(fullBleedPlayer = enabled) }
    }

    fun setAutoPlayRadio(enabled: Boolean) {
        store.setAutoPlayRadioEnabled(enabled)
        _settings.update { it.copy(autoPlayRadio = enabled) }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private fun recordTrackPlay(track: Track) {
        val updatedRecent = (listOf(track) + _libraryState.value.recentTracks.filterNot { it.id == track.id }).take(40)
        store.saveRecentTracks(updatedRecent)
        val updatedStats = store.recordPlay(track)
        _libraryState.update {
            it.copy(recentTracks = updatedRecent, playStats = updatedStats)
        }
    }

    override fun onCleared() {
        playerController.release()
        super.onCleared()
    }
}
