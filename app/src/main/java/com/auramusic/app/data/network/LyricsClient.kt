package com.auramusic.app.data.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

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

    fun activeIndexAt(positionMs: Long): Int {
        if (syncedLines.isEmpty()) return -1
        var active = -1
        for (i in syncedLines.indices) {
            if (syncedLines[i].timeMs <= positionMs + 250L) {
                if (syncedLines[i].text.isNotBlank()) active = i
            } else {
                break
            }
        }
        return active
    }

    fun activeLineAt(positionMs: Long): String? {
        if (syncedLines.isEmpty()) {
            return plainLyrics?.lineSequence()?.firstOrNull { it.isNotBlank() }
        }
        val idx = activeIndexAt(positionMs)
        return if (idx >= 0) syncedLines[idx].text
        else syncedLines.firstOrNull { it.text.isNotBlank() }?.text
    }
}

internal data class LrcLibCandidate(
    val trackName: String,
    val artistName: String,
    val durationSeconds: Double?,
    val syncedLyrics: String?,
    val plainLyrics: String?
)

object LyricsClient {
    private const val TAG = "LyricsClient"
    private val cache = ConcurrentHashMap<String, TrackLyrics>()
    private val json = Json { ignoreUnknownKeys = true }
    private val LRC_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]\s*(.*)""")

    suspend fun fetchLyrics(
        trackId: String,
        title: String,
        artist: String,
        durationSeconds: Long = 0L
    ): TrackLyrics = withContext(Dispatchers.IO) {
        cache[trackId]?.let { return@withContext it }

        val cleanTitle = cleanTrackTitle(title)
        val cleanArtist = cleanArtistName(artist)

        // Distinguish confirmed empty (not found) vs transient network error:
        // ONLY cache when no IO/server error occurred.
        var hadNetworkError = false
        val fetched = try {
            fetchFromLrcLib(cleanTitle, cleanArtist, durationSeconds)
        } catch (ioe: IOException) {
            hadNetworkError = true
            Log.w(TAG, "Network error fetching lyrics for $cleanTitle: ${ioe.message}")
            TrackLyrics()
        } catch (e: Exception) {
            hadNetworkError = true
            Log.w(TAG, "Unexpected error fetching lyrics for $cleanTitle: ${e.message}")
            TrackLyrics()
        }

        if (!hadNetworkError) {
            cache[trackId] = fetched
        }
        fetched
    }

    fun clearCache() {
        cache.clear()
    }

    @Throws(IOException::class)
    private fun fetchFromLrcLib(
        title: String,
        artist: String,
        durationSeconds: Long
    ): TrackLyrics {
        if (title.isBlank()) return TrackLyrics()

        // 1. Exact /api/get lookup with duration parameter
        if (artist.isNotBlank()) {
            val encTitle = URLEncoder.encode(title, "UTF-8")
            val encArtist = URLEncoder.encode(artist, "UTF-8")
            val durationPart = if (durationSeconds > 0L) "&duration=$durationSeconds" else ""
            val exactUrl = "https://lrclib.net/api/get?track_name=$encTitle&artist_name=$encArtist$durationPart"
            queryExactEndpoint(exactUrl)?.let { if (!it.isEmpty) return it }
        }

        // 2. Search with cleaned title + primary artist, selecting best match by duration
        if (artist.isNotBlank()) {
            val combinedQuery = URLEncoder.encode("$title $artist".trim(), "UTF-8")
            val candidates = querySearchEndpoint("https://lrclib.net/api/search?q=$combinedQuery")
            selectBestCandidate(candidates, title, artist, durationSeconds)?.let { best ->
                val lyrics = best.toTrackLyrics()
                if (!lyrics.isEmpty) return lyrics
            }
        }

        // 3. Fallback: title-only search filtered by duration proximity
        val titleQuery = URLEncoder.encode(title, "UTF-8")
        val titleCandidates = querySearchEndpoint("https://lrclib.net/api/search?track_name=$titleQuery")
        selectBestCandidate(titleCandidates, title, artist, durationSeconds, requireCloseDuration = true)?.let { best ->
            val lyrics = best.toTrackLyrics()
            if (!lyrics.isEmpty) return lyrics
        }

        return TrackLyrics()
    }

    @Throws(IOException::class)
    private fun queryExactEndpoint(url: String): TrackLyrics? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "XiviX-Music/1.3.0")
            .build()
        OkHttpDownloader.instance.client.newCall(req).execute().use { resp ->
            if (resp.code == 404) return null
            if (!resp.isSuccessful) throw IOException("LRCLIB HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return null
            val obj = json.parseToJsonElement(body) as? JsonObject ?: return null
            return parseCandidate(obj).toTrackLyrics()
        }
    }

    @Throws(IOException::class)
    private fun querySearchEndpoint(url: String): List<LrcLibCandidate> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "XiviX-Music/1.3.0")
            .build()
        OkHttpDownloader.instance.client.newCall(req).execute().use { resp ->
            if (resp.code == 404) return emptyList()
            if (!resp.isSuccessful) throw IOException("LRCLIB search HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val array = json.parseToJsonElement(body) as? JsonArray ?: return emptyList()
            return array.mapNotNull { (it as? JsonObject)?.let(::parseCandidate) }
        }
    }

    private fun parseCandidate(obj: JsonObject): LrcLibCandidate {
        return LrcLibCandidate(
            trackName = obj["trackName"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            artistName = obj["artistName"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            durationSeconds = obj["duration"]?.jsonPrimitive?.doubleOrNull,
            syncedLyrics = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull,
            plainLyrics = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull
        )
    }

    private fun LrcLibCandidate.toTrackLyrics(): TrackLyrics =
        TrackLyrics(syncedLines = parseLrc(syncedLyrics), plainLyrics = plainLyrics)

    internal fun selectBestCandidate(
        candidates: List<LrcLibCandidate>,
        expectedTitle: String,
        expectedArtist: String,
        durationSeconds: Long,
        requireCloseDuration: Boolean = false
    ): LrcLibCandidate? {
        val nonEmpty = candidates.filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
        if (nonEmpty.isEmpty()) return null

        val normTitle = expectedTitle.lowercase().trim()
        val normArtist = expectedArtist.lowercase().trim()

        val scored = nonEmpty.mapNotNull { candidate ->
            val durDiff = if (durationSeconds > 0L && candidate.durationSeconds != null) {
                abs(candidate.durationSeconds - durationSeconds.toDouble())
            } else {
                null
            }

            if (requireCloseDuration && durDiff != null && durDiff > 15.0) {
                return@mapNotNull null
            }

            var score = 0
            if (!candidate.syncedLyrics.isNullOrBlank()) score += 40
            if (durDiff != null) {
                score += when {
                    durDiff <= 3.0 -> 50
                    durDiff <= 8.0 -> 35
                    durDiff <= 15.0 -> 15
                    durDiff <= 30.0 -> -10
                    else -> -45
                }
            }

            val candTitle = candidate.trackName.lowercase()
            val candArtist = candidate.artistName.lowercase()
            if (normTitle.isNotEmpty() && (candTitle == normTitle || candTitle.contains(normTitle) || normTitle.contains(candTitle))) {
                score += 25
            }
            if (normArtist.isNotEmpty() && (candArtist.contains(normArtist) || normArtist.contains(candArtist))) {
                score += 25
            }

            candidate to score
        }

        val best = scored.maxByOrNull { it.second } ?: return null
        return if (best.second >= 10) best.first else null
    }

    internal fun parseLrc(raw: String?): List<LyricLine> {
        if (raw.isNullOrBlank()) return emptyList()
        val result = mutableListOf<LyricLine>()
        for (line in raw.lines()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val matches = LRC_REGEX.findAll(trimmed).toList()
            if (matches.isEmpty()) continue
            // Handle lines with a single timestamp (standard) cleanly
            val match = matches.first()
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

    internal fun cleanTrackTitle(title: String): String {
        var s = title.trim()
        // Drop everything after pipe separators such as "Judul | Official Video | Artis"
        s = s.substringBefore("|").trim()
        // Strip bracketed tags [Official MV], [Lyrics], etc.
        s = s.replace(Regex("""\[[^]]*]"""), " ")
        // Strip parenthesized tags (Official Video), (feat. X), (Remastered 2015), (Live), etc.
        s = s.replace(
            Regex(
                """\([^)]*(official|video|audio|lyric|remaster|live|feat\.?|ft\.?|mv|hd|4k|visualizer|version|edit|cover|topic)[^)]*\)""",
                RegexOption.IGNORE_CASE
            ),
            " "
        )
        // Strip trailing dash qualifiers like " - Official Music Video", " - Lyrics", " - 2015 Remaster"
        s = s.replace(
            Regex(
                """\s*[-–—]\s*(official(\s+music)?\s+(video|audio|mv)|lyrics?(\s+video)?|visualizer|audio|hd|4k|\d{4}\s+remaster(ed)?|remaster(ed)?).*$""",
                RegexOption.IGNORE_CASE
            ),
            ""
        )
        // Strip inline "feat. ..." / "ft. ..."
        s = s.replace(Regex("""\s+(feat\.?|ft\.?)\s+.*$""", RegexOption.IGNORE_CASE), "")
        return s.replace(Regex("""\s+"""), " ").trim()
    }

    internal fun cleanArtistName(artist: String): String {
        var s = artist.trim()
        // Strip YouTube auto-generated channel suffixes
        s = s.replace(Regex("""\s*[-–—]\s*Topic$""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""\s*VEVO$""", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("""\s*Official$""", RegexOption.IGNORE_CASE), "")
        // Take the primary artist if multiple artists are joined
        s = s.split(
            Regex("""\s*(,|&|/|•|·|\bfeat\.?\b|\bft\.?\b|\bfeaturing\b|\bx\b|×)\s*""", RegexOption.IGNORE_CASE)
        ).firstOrNull().orEmpty()
        return s.replace(Regex("""\s+"""), " ").trim()
    }
}
