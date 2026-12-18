package com.auramusic.app.data.storage

import android.content.SharedPreferences
import com.auramusic.app.data.model.DownloadedTrack
import com.auramusic.app.data.model.LocalPlaylist
import com.auramusic.app.data.model.Track
import com.auramusic.app.ui.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalLibraryStoreTest {

    private class InMemorySharedPreferences : SharedPreferences {
        private val map = LinkedHashMap<String, Any?>()

        override fun getAll(): MutableMap<String, *> = HashMap(map)

        override fun getString(key: String, defValue: String?): String? =
            (map[key] as? String) ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? =
            (map[key] as? Set<String>)?.toMutableSet() ?: defValues

        override fun getInt(key: String, defValue: Int): Int =
            (map[key] as? Int) ?: defValue

        override fun getLong(key: String, defValue: Long): Long =
            (map[key] as? Long) ?: defValue

        override fun getFloat(key: String, defValue: Float): Float =
            (map[key] as? Float) ?: defValue

        override fun getBoolean(key: String, defValue: Boolean): Boolean =
            (map[key] as? Boolean) ?: defValue

        override fun contains(key: String): Boolean = map.containsKey(key)

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = LinkedHashMap<String, Any?>()
            private val removals = HashSet<String>()
            private var clearAll = false

            override fun putString(key: String, value: String?): SharedPreferences.Editor {
                pending[key] = value
                return this
            }

            override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor {
                pending[key] = values?.toSet()
                return this
            }

            override fun putInt(key: String, value: Int): SharedPreferences.Editor {
                pending[key] = value
                return this
            }

            override fun putLong(key: String, value: Long): SharedPreferences.Editor {
                pending[key] = value
                return this
            }

            override fun putFloat(key: String, value: Float): SharedPreferences.Editor {
                pending[key] = value
                return this
            }

            override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor {
                pending[key] = value
                return this
            }

            override fun remove(key: String): SharedPreferences.Editor {
                removals.add(key)
                pending.remove(key)
                return this
            }

            override fun clear(): SharedPreferences.Editor {
                clearAll = true
                pending.clear()
                return this
            }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (clearAll) map.clear()
                removals.forEach { map.remove(it) }
                pending.forEach { (k, v) ->
                    if (v == null) map.remove(k) else map[k] = v
                }
            }
        }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    }

    private fun sampleTrack(id: String, title: String = "Track $id") = Track(
        id = id,
        title = title,
        artist = "Artist $id",
        album = "Album $id",
        durationSeconds = 200L
    )

    @Test
    fun favoritesAndPlaylists_roundTripCleanly() {
        val store = LocalLibraryStore(InMemorySharedPreferences())
        val t1 = sampleTrack("v1")
        val t2 = sampleTrack("v2")

        store.saveFavorites(listOf(t1, t2))
        assertEquals(listOf(t1, t2), store.getFavorites())

        val pl = LocalPlaylist(id = "pl1", name = "Midnight", tracks = listOf(t1))
        store.savePlaylists(listOf(pl))
        assertEquals(listOf(pl), store.getPlaylists())
    }

    @Test
    fun recordPlay_incrementsAndSortsByPlayCountDescending() {
        val store = LocalLibraryStore(InMemorySharedPreferences())
        val a = sampleTrack("a")
        val b = sampleTrack("b")

        store.recordPlay(a)
        store.recordPlay(b)
        store.recordPlay(b)
        val stats = store.recordPlay(b)

        assertEquals(2, stats.size)
        assertEquals("b", stats[0].track.id)
        assertEquals(3, stats[0].playCount)
        assertEquals("a", stats[1].track.id)
        assertEquals(1, stats[1].playCount)
    }

    @Test
    fun getDownloadedTracks_prunesMissingFilesAutomatically() {
        val existingPaths = mutableSetOf("/music/v1.m4a")
        val store = LocalLibraryStore(
            prefs = InMemorySharedPreferences(),
            fileExists = { path -> path in existingPaths }
        )

        val d1 = DownloadedTrack(sampleTrack("v1"), "/music/v1.m4a", 3_000_000L, 1000L)
        val d2 = DownloadedTrack(sampleTrack("v2"), "/music/missing.m4a", 4_000_000L, 2000L)
        store.saveDownloadedTracks(listOf(d1, d2))

        val loaded = store.getDownloadedTracks()
        assertEquals(1, loaded.size)
        assertEquals("v1", loaded.first().track.id)
    }

    @Test
    fun searchHistory_capsAtFifteenAndClears() {
        val store = LocalLibraryStore(InMemorySharedPreferences())
        val queries = (1..20).map { "query $it" }
        store.saveRecentSearches(queries)

        assertEquals(15, store.getRecentSearches().size)
        assertEquals("query 1", store.getRecentSearches().first())

        store.clearRecentSearches()
        assertTrue(store.getRecentSearches().isEmpty())
    }

    @Test
    fun settings_persistLanguageAndToggles() {
        val store = LocalLibraryStore(InMemorySharedPreferences())

        // Defaults
        assertEquals(AppLanguage.ENGLISH, store.getLanguage())
        assertFalse(store.isDynamicAlbumThemeEnabled())
        assertTrue(store.isFullBleedPlayerEnabled())
        assertTrue(store.isAutoPlayRadioEnabled())

        store.setLanguage(AppLanguage.INDONESIAN)
        store.setDynamicAlbumThemeEnabled(true)
        store.setFullBleedPlayerEnabled(false)
        store.setAutoPlayRadioEnabled(false)

        assertEquals(AppLanguage.INDONESIAN, store.getLanguage())
        assertTrue(store.isDynamicAlbumThemeEnabled())
        assertFalse(store.isFullBleedPlayerEnabled())
        assertFalse(store.isAutoPlayRadioEnabled())
    }
}

