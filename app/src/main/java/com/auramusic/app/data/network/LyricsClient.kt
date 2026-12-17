package com.auramusic.app.data.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class TrackLyrics(
    val syncedLines: List<LyricLine> = emptyList(),
    val plainLyrics: String? = null
) {
    val isEmpty: Boolean
        get() = syncedLines.isEmpty() && plainLyrics.isNullOrBlank()

    fun activeLineAt(positionMs: Long): String? {
        if (syncedLines.isEmpty()) {
            return plainLyrics?.lineSequence()?.firstOrNull { it.isNotBlank() }
        }
        var current: String? = null
        for (line in syncedLines) {
            if (line.timeMs <= positionMs + 250L) {
                if (line.text.isNotBlank()) current = line.text
            } else {
                break
            }
        }
        return current ?: syncedLines.firstOrNull { it.text.isNotBlank() }?.text
    }
}

object LyricsClient {
    private const val TAG = "LyricsClient"
    private val cache = ConcurrentHashMap<String, TrackLyrics>()
    private val json = Json { ignoreUnknownKeys = true }
    private val LRC_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]\s*(.*)""")

    suspend fun fetchLyrics(trackId: String, title: String, artist: String): TrackLyrics = withContext(Dispatchers.IO) {
        cache[trackId]?.let { return@withContext it }

        val cleanTitle = cleanQueryText(title)
        val cleanArtist = cleanQueryText(artist)

        val fetched = runCatching {
            fetchFromLrcLib(cleanTitle, cleanArtist)
        }.onFailure {
            Log.w(TAG, "Lyrics fetch failed for $cleanTitle: ${it.message}")
        }.getOrDefault(TrackLyrics())

        cache[trackId] = fetched
        fetched
    }

    private fun fetchFromLrcLib(title: String, artist: String): TrackLyrics {
        val encTitle = URLEncoder.encode(title, "UTF-8")
        val encArtist = URLEncoder.encode(artist, "UTF-8")

        // Try exact match first
        val exactUrl = "https://lrclib.net/api/get?track_name=$encTitle&artist_name=$encArtist"
        queryEndpoint(exactUrl)?.let { if (!it.isEmpty) return it }

        // Fallback to search endpoint
        val searchQuery = URLEncoder.encode("$title $artist".trim(), "UTF-8")
        val searchUrl = "https://lrclib.net/api/search?q=$searchQuery"
        val req = Request.Builder()
            .url(searchUrl)
            .header("User-Agent", "XiviX-Music/1.2.0")
            .build()

        OkHttpDownloader.instance.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return TrackLyrics()
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return TrackLyrics()
            val array = json.parseToJsonElement(body) as? JsonArray ?: return TrackLyrics()
            val firstWithSynced = array
                .mapNotNull { it as? JsonObject }
                .firstOrNull { !it["syncedLyrics"]?.jsonPrimitive?.contentOrNull.isNullOrBlank() }
                ?: array.firstOrNull() as? JsonObject
                ?: return TrackLyrics()
            return parseLyricsObject(firstWithSynced)
        }
    }

    private fun queryEndpoint(url: String): TrackLyrics? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "XiviX-Music/1.2.0")
            .build()
        OkHttpDownloader.instance.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return null
            val obj = json.parseToJsonElement(body) as? JsonObject ?: return null
            return parseLyricsObject(obj)
        }
    }

    private fun parseLyricsObject(obj: JsonObject): TrackLyrics {
        val syncedRaw = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull
        val plainRaw = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull
        val lines = parseLrc(syncedRaw)
        return TrackLyrics(syncedLines = lines, plainLyrics = plainRaw)
    }

    private fun parseLrc(raw: String?): List<LyricLine> {
        if (raw.isNullOrBlank()) return emptyList()
        val result = mutableListOf<LyricLine>()
        for (line in raw.lines()) {
            val match = LRC_REGEX.find(line.trim()) ?: continue
            val min = match.groupValues[1].toLongOrNull() ?: continue
            val sec = match.groupValues[2].toLongOrNull() ?: continue
            val fracStr = match.groupValues[3]
            val millis = when (fracStr.length) {
                0 -> 0L
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                else -> fracStr.take(3).toLongOrNull() ?: 0L
            }
            val text = match.groupValues[4].trim()
            result.add(LyricLine(timeMs = min * 60_000L + sec * 1000L + millis, text = text))
        }
        return result.sortedBy { it.timeMs }
    }

    private fun cleanQueryText(text: String): String {
        return text
            .replace(Regex("""\(.*?(official|video|audio|lyric|remaster|live|feat\.|ft\.).*?\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\[.*?]"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}

