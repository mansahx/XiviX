package com.auramusic.app.data.network

import android.util.Log
import com.auramusic.app.data.model.ResolvedStream
import com.auramusic.app.data.model.SearchFilter
import com.auramusic.app.data.model.SearchSuggestionsResult
import com.auramusic.app.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

object YouTubeMusicClient {
    private const val TAG = "YouTubeMusicClient"
    private const val YTM_SEARCH_URL = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false"
    private const val YTM_SUGGEST_URL = "https://music.youtube.com/youtubei/v1/music/get_search_suggestions?prettyPrint=false"
    private const val YTM_NEXT_URL = "https://music.youtube.com/youtubei/v1/next?prettyPrint=false"
    private const val YT_PLAYER_URL = "https://youtubei.googleapis.com/youtubei/v1/player?prettyPrint=false"
    private const val YTM_CLIENT_VERSION = "1.20260707.12.00"

    private val initialized = AtomicBoolean(false)
    private val streamCache = ConcurrentHashMap<String, ResolvedStream>()
    private val feedCache = ConcurrentHashMap<String, List<Track>>()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun init() {
        if (initialized.compareAndSet(false, true)) {
            NewPipe.init(
                OkHttpDownloader.instance,
                Localization.DEFAULT,
                ContentCountry.DEFAULT
            )
        }
    }

    suspend fun getSearchSuggestions(input: String): SearchSuggestionsResult = withContext(Dispatchers.IO) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return@withContext SearchSuggestionsResult()

        runCatching {
            val payload = buildJsonObject {
                put("input", trimmed)
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", YTM_CLIENT_VERSION)
                        put("hl", "id")
                        put("gl", "ID")
                    }
                }
            }.toString()

            val request = Request.Builder()
                .url(YTM_SUGGEST_URL)
                .post(payload.toRequestBody(OkHttpDownloader.JSON_MEDIA_TYPE))
                .header("User-Agent", OkHttpDownloader.USER_AGENT)
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header("X-YouTube-Client-Name", "67")
                .header("X-YouTube-Client-Version", YTM_CLIENT_VERSION)
                .build()

            OkHttpDownloader.instance.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use SearchSuggestionsResult()
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use SearchSuggestionsResult()

                val root = json.parseToJsonElement(body).jsonObject
                val queries = mutableListOf<String>()
                findByKey(root, "searchSuggestionRenderer") { el ->
                    val obj = el as? JsonObject ?: return@findByKey
                    val q = obj["navigationEndpoint"]?.jsonObject
                        ?.get("searchEndpoint")?.jsonObject
                        ?.get("query")?.jsonPrimitive?.contentOrNull
                        ?: obj["suggestion"]?.jsonObject?.let { extractRunsText(it) }
                    if (!q.isNullOrBlank()) queries.add(q.trim())
                }

                val recommendedTracks = parseResponsiveListItems(root).take(5)
                SearchSuggestionsResult(
                    queries = queries.distinctBy { it.lowercase() }.take(8),
                    recommendedTracks = recommendedTracks
                )
            }
        }.onFailure {
            Log.w(TAG, "Search suggestions failed: ${it.message}")
        }.getOrDefault(SearchSuggestionsResult())
    }

    suspend fun searchSongs(
        query: String,
        filter: SearchFilter = SearchFilter.SONGS,
        useCache: Boolean = false
    ): List<Track> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val cacheKey = "${filter.name}:$trimmed"

        if (useCache) {
            feedCache[cacheKey]?.let { cached ->
                if (cached.isNotEmpty()) return@withContext cached
            }
        }

        val innerTubeResults = runCatching { searchViaInnerTube(trimmed, filter) }
            .onFailure { Log.w(TAG, "InnerTube search failed, falling back to NewPipe", it) }
            .getOrDefault(emptyList())

        val finalResults = if (innerTubeResults.isNotEmpty()) {
            innerTubeResults
        } else {
            runCatching { searchViaNewPipe(trimmed, filter) }
                .onFailure { Log.e(TAG, "NewPipe search failed", it) }
                .getOrDefault(emptyList())
        }

        if (useCache && finalResults.isNotEmpty()) {
            feedCache[cacheKey] = finalResults
        }
        finalResults
    }

    suspend fun getRelatedTracks(videoId: String): List<Track> = withContext(Dispatchers.IO) {
        val innerTubeNext = runCatching { fetchUpNextViaInnerTube(videoId) }
            .onFailure { Log.w(TAG, "InnerTube next failed, trying NewPipe related", it) }
            .getOrDefault(emptyList())

        if (innerTubeNext.isNotEmpty()) {
            return@withContext innerTubeNext
        }

        runCatching {
            init()
            val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
            info.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { item -> item.toTrack() }
                .filter { it.id != videoId }
                .take(20)
        }.getOrDefault(emptyList())
    }

    suspend fun resolveStreamLegacy(videoId: String): Result<ResolvedStream> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        streamCache[videoId]?.let { cached ->
            if (cached.expiresAtMs > now + 60_000L) {
                return@withContext Result.success(cached)
            }
        }

        val innerTubeResult = runCatching {
            resolveViaInnerTubePlayer(videoId, now)
        }
        if (innerTubeResult.isSuccess) {
            val resolved = innerTubeResult.getOrThrow()
            streamCache[videoId] = resolved
            return@withContext Result.success(resolved)
        }

        val newPipeResult = runCatching {
            init()
            val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
            val audioStreams = info.audioStreams
                .filter { !it.content.isNullOrBlank() && it.isUrl }
                .sortedWith(
                    compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                        val format = it.format?.mimeType.orEmpty()
                        if (format.contains("mp4") || format.contains("m4a") || format.contains("webm")) 1 else 0
                    }.thenByDescending { it.averageBitrate }
                )

            val best = audioStreams.firstOrNull()
                ?: throw IllegalStateException("No playable audio streams found via NewPipe")

            ResolvedStream(
                trackId = videoId,
                streamUrl = best.content,
                mimeType = best.format?.mimeType ?: "audio/mp4",
                bitrateKbps = best.averageBitrate.coerceAtLeast(128),
                expiresAtMs = now + 3 * 60 * 60 * 1000L,
                clientName = "NEWPIPE",
                headers = mapOf("User-Agent" to OkHttpDownloader.USER_AGENT)
            )
        }

        if (newPipeResult.isSuccess) {
            val resolved = newPipeResult.getOrThrow()
            streamCache[videoId] = resolved
            return@withContext Result.success(resolved)
        }

        Result.failure(
            innerTubeResult.exceptionOrNull()
                ?: newPipeResult.exceptionOrNull()
                ?: IllegalStateException("Unable to extract audio stream for $videoId")
        )
    }

    private fun searchViaInnerTube(query: String, filter: SearchFilter): List<Track> {
        val payload = buildJsonObject {
            put("query", query)
            filter.param?.let { put("params", it) }
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", YTM_CLIENT_VERSION)
                    put("hl", "en")
                    put("gl", "ID")
                }
            }
        }.toString()

        val request = Request.Builder()
            .url(YTM_SEARCH_URL)
            .post(payload.toRequestBody(OkHttpDownloader.JSON_MEDIA_TYPE))
            .header("User-Agent", OkHttpDownloader.USER_AGENT)
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .header("X-YouTube-Client-Name", "67")
            .header("X-YouTube-Client-Version", YTM_CLIENT_VERSION)
            .build()

        OkHttpDownloader.instance.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val root = json.parseToJsonElement(body).jsonObject

            val combined = mutableListOf<Track>()
            // Capture Top Result card (musicCardShelfRenderer) first when present
            parseCardShelfTopResult(root)?.let { combined.add(it) }
            combined.addAll(parseResponsiveListItems(root))
            return combined.distinctBy { it.id }.take(25)
        }
    }

    private fun parseCardShelfTopResult(root: JsonObject): Track? {
        var found: Track? = null
        findByKey(root, "musicCardShelfRenderer") { element ->
            if (found != null) return@findByKey
            val obj = element as? JsonObject ?: return@findByKey
            val videoId = findFirstStringByKey(obj, "videoId") ?: return@findByKey
            val title = obj["title"]?.jsonObject?.let { extractRunsText(it) }.orEmpty()
            if (title.isBlank()) return@findByKey

            val subtitleRuns = obj["subtitle"]?.jsonObject?.get("runs")?.jsonArray
                ?.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && it != "•" && it != "·" && !it.equals("Song", ignoreCase = true) && !it.equals("Video", ignoreCase = true) }
                .orEmpty()

            var duration = 0L
            var meta: String? = null
            val names = mutableListOf<String>()
            for (part in subtitleRuns) {
                val dur = parseDurationText(part)
                when {
                    dur != null -> duration = dur
                    part.contains("view", ignoreCase = true) || part.contains("play", ignoreCase = true) -> meta = part
                    else -> names.add(part)
                }
            }

            val rawThumb = obj["thumbnail"]?.jsonObject
                ?.get("musicThumbnailRenderer")?.jsonObject
                ?.get("thumbnail")?.jsonObject
                ?.get("thumbnails")?.jsonArray
                ?.mapNotNull { it as? JsonObject }
                ?.maxByOrNull { it["width"]?.jsonPrimitive?.intOrNull ?: 0 }
                ?.get("url")?.jsonPrimitive?.contentOrNull
                .orEmpty()

            found = Track(
                id = videoId,
                title = title,
                artist = names.firstOrNull().orEmpty().ifBlank { "YouTube Music" },
                album = names.getOrNull(1),
                durationSeconds = duration,
                thumbnailUrl = rawThumb,
                highResThumbnailUrl = if (rawThumb.isNotBlank()) Track.upgradeThumbnailUrl(rawThumb) else "",
                subtitleMeta = meta
            )
        }
        return found
    }

    private fun fetchUpNextViaInnerTube(videoId: String): List<Track> {
        val payload = buildJsonObject {
            put("videoId", videoId)
            put("playlistId", "RDAMVM$videoId")
            put("isAudioOnly", true)
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", YTM_CLIENT_VERSION)
                    put("hl", "en")
                    put("gl", "ID")
                }
            }
        }.toString()

        val request = Request.Builder()
            .url(YTM_NEXT_URL)
            .post(payload.toRequestBody(OkHttpDownloader.JSON_MEDIA_TYPE))
            .header("User-Agent", OkHttpDownloader.USER_AGENT)
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .header("X-YouTube-Client-Name", "67")
            .header("X-YouTube-Client-Version", YTM_CLIENT_VERSION)
            .build()

        OkHttpDownloader.instance.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val root = json.parseToJsonElement(body).jsonObject
            val tracks = mutableListOf<Track>()
            collectPlaylistPanelRenderers(root, tracks)
            return tracks.distinctBy { it.id }.filter { it.id != videoId }.take(20)
        }
    }

    private fun resolveViaInnerTubePlayer(videoId: String, now: Long): ResolvedStream {
        val clients = listOf(
            Triple("IOS", "21.03.1", "com.google.ios.youtube/21.03.1 (iPhone16,2; U; CPU iOS 18_2 like Mac OS X;)"),
            Triple("ANDROID_VR", "1.61.48", "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12; en_US; Oculus Quest 3; Build/SQ3A.220605.009.A1; Cronet/132.0.6808.3)")
        )

        var lastError: Throwable? = null
        for ((clientName, clientVersion, userAgent) in clients) {
            try {
                val payload = buildJsonObject {
                    put("videoId", videoId)
                    put("contentCheckOk", true)
                    put("racyCheckOk", true)
                    putJsonObject("context") {
                        putJsonObject("client") {
                            put("clientName", clientName)
                            put("clientVersion", clientVersion)
                            put("hl", "en")
                            put("gl", "US")
                        }
                    }
                }.toString()

                val request = Request.Builder()
                    .url(YT_PLAYER_URL)
                    .post(payload.toRequestBody(OkHttpDownloader.JSON_MEDIA_TYPE))
                    .header("User-Agent", userAgent)
                    .build()

                OkHttpDownloader.instance.client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use
                    val body = response.body?.string().orEmpty()
                    val root = json.parseToJsonElement(body).jsonObject
                    val adaptive = root["streamingData"]?.jsonObject?.get("adaptiveFormats")?.jsonArray
                        ?: return@use

                    val best = adaptive
                        .mapNotNull { it as? JsonObject }
                        .filter { obj ->
                            val mime = obj["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty()
                            val url = obj["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                            mime.startsWith("audio/") && url.startsWith("http")
                        }
                        .maxByOrNull { it["bitrate"]?.jsonPrimitive?.intOrNull ?: 0 }

                    if (best != null) {
                        val url = best["url"]!!.jsonPrimitive.content
                        val mime = best["mimeType"]?.jsonPrimitive?.contentOrNull?.substringBefore(";") ?: "audio/mp4"
                        val bitrate = (best["bitrate"]?.jsonPrimitive?.intOrNull ?: 128_000) / 1000
                        return ResolvedStream(
                            trackId = videoId,
                            streamUrl = url,
                            mimeType = mime,
                            bitrateKbps = bitrate,
                            expiresAtMs = now + 3 * 60 * 60 * 1000L,
                            clientName = clientName,
                            headers = mapOf("User-Agent" to userAgent)
                        )
                    }
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw lastError ?: IllegalStateException("No audio stream found via InnerTube player")
    }

    private fun searchViaNewPipe(query: String, filter: SearchFilter): List<Track> {
        init()
        val npFilter = when (filter) {
            SearchFilter.VIDEOS -> listOf("videos")
            else -> listOf("music_songs")
        }
        val extractor = ServiceList.YouTube.getSearchExtractor(query, npFilter, "")
        extractor.fetchPage()
        return extractor.initialPage.items
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull { it.toTrack() }
            .distinctBy { it.id }
            .take(25)
    }

    private fun StreamInfoItem.toTrack(): Track? {
        val videoId = extractVideoId(url) ?: return null
        val thumb = thumbnails.maxByOrNull { it.width }?.url.orEmpty()
        return Track(
            id = videoId,
            title = name.orEmpty().ifBlank { "Untitled" },
            artist = uploaderName.orEmpty().ifBlank { "Unknown Artist" },
            durationSeconds = duration.coerceAtLeast(0L),
            thumbnailUrl = thumb,
            highResThumbnailUrl = Track.upgradeThumbnailUrl(thumb)
        )
    }

    private fun parseResponsiveListItems(root: JsonObject): List<Track> {
        val tracks = mutableListOf<Track>()
        findByKey(root, "musicResponsiveListItemRenderer") { element ->
            val obj = element as? JsonObject ?: return@findByKey
            val videoId = obj["playlistItemData"]?.jsonObject?.get("videoId")?.jsonPrimitive?.contentOrNull
                ?: findFirstStringByKey(obj, "videoId")
                ?: return@findByKey

            val flexColumns = obj["flexColumns"]?.jsonArray ?: return@findByKey
            val title = flexColumns.getOrNull(0)
                ?.jsonObject?.get("musicResponsiveListItemFlexColumnRenderer")
                ?.jsonObject?.get("text")
                ?.jsonObject?.let { extractRunsText(it) }
                .orEmpty()

            if (title.isBlank()) return@findByKey

            val subtitleRuns = flexColumns.getOrNull(1)
                ?.jsonObject?.get("musicResponsiveListItemFlexColumnRenderer")
                ?.jsonObject?.get("text")
                ?.jsonObject?.get("runs")?.jsonArray
                ?.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }
                ?.map { it.trim() }
                ?.filter {
                    it.isNotEmpty() &&
                        it != "•" &&
                        it != "·" &&
                        !it.equals("Song", ignoreCase = true) &&
                        !it.equals("Video", ignoreCase = true)
                }
                .orEmpty()

            var durationSeconds = 0L
            var playsOrViews: String? = null
            val cleanedMeta = mutableListOf<String>()
            for (part in subtitleRuns) {
                val parsedDur = parseDurationText(part)
                when {
                    parsedDur != null -> durationSeconds = parsedDur
                    part.endsWith("plays", ignoreCase = true) ||
                        part.endsWith("views", ignoreCase = true) ||
                        part.contains("ditonton", ignoreCase = true) -> playsOrViews = part
                    else -> cleanedMeta.add(part)
                }
            }

            val artist = cleanedMeta.firstOrNull().orEmpty().ifBlank { "YouTube Music" }
            val album = cleanedMeta.getOrNull(1)

            val thumbnails = obj["thumbnail"]?.jsonObject
                ?.get("musicThumbnailRenderer")?.jsonObject
                ?.get("thumbnail")?.jsonObject
                ?.get("thumbnails")?.jsonArray

            val rawThumb = thumbnails
                ?.mapNotNull { it as? JsonObject }
                ?.maxByOrNull { it["width"]?.jsonPrimitive?.intOrNull ?: 0 }
                ?.get("url")?.jsonPrimitive?.contentOrNull
                .orEmpty()

            tracks.add(
                Track(
                    id = videoId,
                    title = title,
                    artist = artist,
                    album = album,
                    durationSeconds = durationSeconds,
                    thumbnailUrl = rawThumb,
                    highResThumbnailUrl = if (rawThumb.isNotBlank()) Track.upgradeThumbnailUrl(rawThumb) else "",
                    subtitleMeta = playsOrViews
                )
            )
        }
        return tracks.distinctBy { it.id }.take(25)
    }

    private fun collectPlaylistPanelRenderers(root: JsonElement, out: MutableList<Track>) {
        findByKey(root, "playlistPanelVideoRenderer") { element ->
            val obj = element as? JsonObject ?: return@findByKey
            val videoId = obj["videoId"]?.jsonPrimitive?.contentOrNull ?: return@findByKey
            val title = obj["title"]?.jsonObject?.let { extractRunsText(it) }.orEmpty()
            if (title.isBlank()) return@findByKey

            val artist = obj["longBylineText"]?.jsonObject?.let { extractRunsText(it) }
                ?.substringBefore("•")?.trim()
                ?.ifBlank { null }
                ?: obj["shortBylineText"]?.jsonObject?.let { extractRunsText(it) }.orEmpty().ifBlank { "YouTube Music" }

            val durText = obj["lengthText"]?.jsonObject?.let { extractRunsText(it) }.orEmpty()
            val duration = parseDurationText(durText) ?: 0L

            val rawThumb = obj["thumbnail"]?.jsonObject?.get("thumbnails")?.jsonArray
                ?.mapNotNull { it as? JsonObject }
                ?.maxByOrNull { it["width"]?.jsonPrimitive?.intOrNull ?: 0 }
                ?.get("url")?.jsonPrimitive?.contentOrNull
                .orEmpty()

            out.add(
                Track(
                    id = videoId,
                    title = title,
                    artist = artist,
                    durationSeconds = duration,
                    thumbnailUrl = rawThumb,
                    highResThumbnailUrl = if (rawThumb.isNotBlank()) Track.upgradeThumbnailUrl(rawThumb) else ""
                )
            )
        }
    }

    private fun extractRunsText(obj: JsonObject): String {
        val runs = obj["runs"] as? JsonArray ?: return obj["simpleText"]?.jsonPrimitive?.contentOrNull.orEmpty()
        return runs.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }.joinToString("")
    }

    private fun findByKey(element: JsonElement, targetKey: String, onFound: (JsonElement) -> Unit) {
        when (element) {
            is JsonObject -> {
                for ((k, v) in element) {
                    if (k == targetKey) {
                        onFound(v)
                    } else {
                        findByKey(v, targetKey, onFound)
                    }
                }
            }
            is JsonArray -> {
                for (item in element) {
                    findByKey(item, targetKey, onFound)
                }
            }
            is JsonPrimitive -> Unit
        }
    }

    private fun findFirstStringByKey(element: JsonElement, targetKey: String): String? {
        when (element) {
            is JsonObject -> {
                element[targetKey]?.let { value ->
                    if (value is JsonPrimitive && value.isString) return value.content
                }
                for ((_, v) in element) {
                    findFirstStringByKey(v, targetKey)?.let { return it }
                }
            }
            is JsonArray -> {
                for (item in element) {
                    findFirstStringByKey(item, targetKey)?.let { return it }
                }
            }
            is JsonPrimitive -> Unit
        }
        return null
    }

    private fun parseDurationText(text: String): Long? {
        val parts = text.trim().split(":")
        if (parts.size !in 2..3) return null
        val nums = parts.map { it.toLongOrNull() ?: return null }
        return if (nums.size == 2) {
            nums[0] * 60L + nums[1]
        } else {
            nums[0] * 3600L + nums[1] * 60L + nums[2]
        }
    }

    private fun extractVideoId(url: String): String? {
        val vMatch = Regex("[?&]v=([a-zA-Z0-9_-]{11})").find(url)
        if (vMatch != null) return vMatch.groupValues[1]
        val shortMatch = Regex("youtu\\.be/([a-zA-Z0-9_-]{11})").find(url)
        return shortMatch?.groupValues?.get(1)
    }
}
