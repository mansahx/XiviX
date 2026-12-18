package com.auramusic.app.data.storage

import android.content.Context
import android.content.SharedPreferences
import com.auramusic.app.data.model.DownloadedTrack
import com.auramusic.app.data.model.LocalPlaylist
import com.auramusic.app.data.model.PlayStat
import com.auramusic.app.data.model.Track
import com.auramusic.app.ui.i18n.AppLanguage
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class LocalLibraryStore internal constructor(
    private val prefs: SharedPreferences,
    private val legacyPrefs: SharedPreferences? = null,
    private val fileExists: (String) -> Boolean = { path -> File(path).exists() }
) {
    constructor(context: Context) : this(
        prefs = context.getSharedPreferences("xivix_music_store", Context.MODE_PRIVATE),
        legacyPrefs = context.getSharedPreferences("aura_music_store", Context.MODE_PRIVATE)
    )

    private val json = Json { ignoreUnknownKeys = true }

    init {
        migrateLegacyIfNeeded()
    }

    private fun migrateLegacyIfNeeded() {
        val legacy = legacyPrefs ?: return
        if (!prefs.contains(KEY_FAVORITES) && legacy.contains(KEY_FAVORITES)) {
            prefs.edit()
                .putString(KEY_FAVORITES, legacy.getString(KEY_FAVORITES, null))
                .putString(KEY_RECENT, legacy.getString(KEY_RECENT, null))
                .putString(KEY_SEARCHES, legacy.getString(KEY_SEARCHES, null))
                .apply()
        }
    }

    fun getFavorites(): List<Track> = readJsonList(KEY_FAVORITES)

    fun saveFavorites(tracks: List<Track>) = writeJsonList(KEY_FAVORITES, tracks)

    fun getRecentTracks(): List<Track> = readJsonList(KEY_RECENT)

    fun saveRecentTracks(tracks: List<Track>) = writeJsonList(KEY_RECENT, tracks.take(40))

    fun getDownloadedTracks(): List<DownloadedTrack> {
        val list: List<DownloadedTrack> = readJsonList(KEY_DOWNLOADS)
        val existing = list.filter { fileExists(it.filePath) }
        if (existing.size != list.size) {
            saveDownloadedTracks(existing)
        }
        return existing
    }

    fun saveDownloadedTracks(downloads: List<DownloadedTrack>) = writeJsonList(KEY_DOWNLOADS, downloads)

    fun getPlaylists(): List<LocalPlaylist> = readJsonList(KEY_PLAYLISTS)

    fun savePlaylists(playlists: List<LocalPlaylist>) = writeJsonList(KEY_PLAYLISTS, playlists)

    fun getPlayStats(): List<PlayStat> = readJsonList(KEY_PLAY_STATS)

    fun recordPlay(track: Track): List<PlayStat> {
        val current = getPlayStats().toMutableList()
        val idx = current.indexOfFirst { it.track.id == track.id }
        val now = System.currentTimeMillis()
        if (idx >= 0) {
            val prev = current[idx]
            current[idx] = prev.copy(
                track = track,
                playCount = prev.playCount + 1,
                lastPlayedAtMs = now
            )
        } else {
            current.add(PlayStat(track = track, playCount = 1, lastPlayedAtMs = now))
        }
        val sorted = current
            .sortedWith(compareByDescending<PlayStat> { it.playCount }.thenByDescending { it.lastPlayedAtMs })
            .take(100)
        writeJsonList(KEY_PLAY_STATS, sorted)
        return sorted
    }

    fun getRecentSearches(): List<String> = readJsonList(KEY_SEARCHES)

    fun saveRecentSearches(queries: List<String>) = writeJsonList(KEY_SEARCHES, queries.take(15))

    fun clearRecentSearches() = prefs.edit().remove(KEY_SEARCHES).apply()

    fun getLanguage(): AppLanguage = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code))

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    fun isDynamicAlbumThemeEnabled(): Boolean = prefs.getBoolean(KEY_DYNAMIC_THEME_V2, false)

    fun setDynamicAlbumThemeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_THEME_V2, enabled).apply()
    }

    fun isFullBleedPlayerEnabled(): Boolean = prefs.getBoolean(KEY_FULL_BLEED_PLAYER, true)

    fun setFullBleedPlayerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FULL_BLEED_PLAYER, enabled).apply()
    }

    fun isAutoPlayRadioEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_RADIO, true)

    fun setAutoPlayRadioEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_RADIO, enabled).apply()
    }

    private inline fun <reified T> readJsonList(key: String): List<T> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<T>>(raw) }.getOrDefault(emptyList())
    }

    private inline fun <reified T> writeJsonList(key: String, list: List<T>) {
        prefs.edit().putString(key, json.encodeToString(list)).apply()
    }

    companion object {
        private const val KEY_FAVORITES = "favorites_json"
        private const val KEY_RECENT = "recent_tracks_json"
        private const val KEY_SEARCHES = "recent_searches_json"
        private const val KEY_DOWNLOADS = "downloads_json"
        private const val KEY_PLAYLISTS = "playlists_json"
        private const val KEY_PLAY_STATS = "play_stats_json"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_DYNAMIC_THEME_V2 = "dynamic_album_theme_v2"
        private const val KEY_FULL_BLEED_PLAYER = "full_bleed_player"
        private const val KEY_AUTO_RADIO = "auto_play_radio"
    }
}
