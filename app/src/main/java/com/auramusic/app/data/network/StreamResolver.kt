package com.auramusic.app.data.network

import android.content.Context
import android.util.Log
import com.auramusic.app.data.model.ResolvedStream
import com.vivimusic.tubex.InnerTube
import com.vivimusic.tubex.InnerTubeLogLevel
import com.vivimusic.tubex.InnerTubeLogger
import com.vivimusic.tubex.TubeX
import com.vivimusic.tubex.cipher.PlayerConfigRepository
import com.vivimusic.tubex.cipher.RemotePlayerConfigStore
import com.vivimusic.tubex.cipher.YouTubeCipherService
import com.vivimusic.tubex.extraction.AudioQuality
import com.vivimusic.tubex.extraction.ContentHints
import com.vivimusic.tubex.extraction.ExtractedStream
import com.vivimusic.tubex.extraction.InnerTubeExtractor
import com.vivimusic.tubex.extraction.PoTokenResult
import com.vivimusic.tubex.extraction.TokenProvider
import com.vivimusic.tubex.extraction.TokenProviderCapabilities
import com.vivimusic.tubex.extraction.YtConfigParserImpl
import com.vivimusic.tubex.extraction.generateClientPlaybackNonce
import com.vivimusic.tubex.extraction.strategy.PoTokenProviderKind
import com.vivimusic.tubex.models.YouTubeLocale
import com.vivimusic.tubex.potoken.PoTokenGenerator
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class StreamBlockedException(message: String, cause: Throwable? = null) : IOException(message, cause)

object StreamResolver {
    private const val TAG = "StreamResolver"
    private const val VISITOR_ID_URL = "https://music.youtube.com/youtubei/v1/visitor_id?prettyPrint=false"
    private const val WARMUP_VIDEO_ID = "jNQXAC9IVRw"
    private const val FAILURE_TTL_MS = 5 * 60 * 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initMutex = Mutex()
    private val visitorMutex = Mutex()
    private val streamCache = ConcurrentHashMap<String, ResolvedStream>()
    private val inFlightResolves = ConcurrentHashMap<String, CompletableFuture<Result<ResolvedStream>>>()
    private val failedClientsByVideo = ConcurrentHashMap<String, FailedClients>()

    private data class FailedClients(
        val clients: Set<String>,
        val timestampMs: Long
    )

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var extractor: InnerTubeExtractor? = null

    @Volatile
    private var cipherService: YouTubeCipherService? = null

    @Volatile
    private var poTokenGenerator: PoTokenGenerator? = null

    @Volatile
    private var cachedVisitorData: String? = null

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    private val probeHttpClient: OkHttpClient = OkHttpDownloader.instance.client.newBuilder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .callTimeout(4, TimeUnit.SECONDS)
        .build()

    private val ktorClient: HttpClient by lazy {
        HttpClient(OkHttp) {
            expectSuccess = false
            install(ContentNegotiation) {
                json(json)
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 45_000
                connectTimeoutMillis = 20_000
                socketTimeoutMillis = 45_000
            }
        }
    }

    private val innerTube: InnerTube by lazy {
        InnerTube(ktorClient).apply {
            locale = YouTubeLocale(gl = "US", hl = "en")
        }
    }

    private val logger = InnerTubeLogger { event ->
        val details = if (event.details.isEmpty()) "" else " " + event.details.entries.joinToString(", ", "[", "]") { "${it.key}=${it.value}" }
        val msg = "${event.message}$details"
        when (event.level) {
            InnerTubeLogLevel.DEBUG -> Log.d(TAG, msg)
            InnerTubeLogLevel.INFO -> Log.i(TAG, msg)
            InnerTubeLogLevel.WARN -> Log.w(TAG, msg)
            InnerTubeLogLevel.ERROR -> Log.e(TAG, msg)
        }
    }

    private val configRepository = object : PlayerConfigRepository {
        override val enabled: Boolean = false
        override val sourceUrl: String = ""
        override val defaultSourceUrl: String = ""
        override var cachedJson: String = ""
        override var cachedAtMs: Long = 0L
        override var cachedSourceUrl: String = ""
        override var cachedEtag: String = ""
    }

    private val tokenProvider = object : TokenProvider {
        override val capabilities = TokenProviderCapabilities(
            providers = setOf(PoTokenProviderKind.WEB_BOTGUARD),
            usesWebView = true
        )

        override suspend fun getPoToken(
            videoId: String,
            visitorData: String,
            cookie: String?
        ): PoTokenResult? {
            val gen = poTokenGenerator ?: return null
            val effectiveVd = visitorData.ifBlank { ensureVisitorData().orEmpty() }
            if (effectiveVd.isBlank()) return null
            return runCatching {
                gen.getWebClientPoToken(videoId, effectiveVd)?.let { token ->
                    PoTokenResult(
                        playerRequestToken = token.playerRequestPoToken,
                        streamingDataToken = token.streamingDataPoToken,
                        visitorData = effectiveVd
                    )
                }
            }.onFailure {
                Log.w(TAG, "PoToken generation error: ${it.message}")
            }.getOrNull()
        }

        override suspend fun prewarm(cookie: String?) {
            val gen = poTokenGenerator ?: return
            val vd = ensureVisitorData() ?: return
            runCatching { gen.getWebClientPoToken(WARMUP_VIDEO_ID, vd) }
                .onFailure { Log.w(TAG, "PoToken prewarm failed: ${it.message}") }
        }

        override suspend fun close() {
            runCatching { poTokenGenerator?.close() }
        }
    }

    @Synchronized
    fun initialize(context: Context) {
        if (appContext == null) {
            val ctx = context.applicationContext
            appContext = ctx
            TubeX.initialize(ctx)
            TubeX.gl = "US"
            TubeX.hl = "en"
            poTokenGenerator = PoTokenGenerator(ctx)
        }
    }

    fun prewarmAsync() {
        scope.launch {
            runCatching {
                ensureVisitorData()
                ensureExtractor().prewarm()
                Log.i(TAG, "StreamResolver prewarm complete (visitorData=${!cachedVisitorData.isNullOrBlank()})")
            }.onFailure {
                Log.w(TAG, "StreamResolver prewarm error: ${it.message}")
            }
        }
    }

    fun getCachedStream(videoId: String): ResolvedStream? {
        val now = System.currentTimeMillis()
        val cached = streamCache[videoId] ?: return null
        return if (cached.expiresAtMs > now + 45_000L) cached else null
    }

    fun markClientFailed(videoId: String, clientName: String) {
        streamCache.remove(videoId)
        inFlightResolves.remove(videoId)
        if (clientName.isNotBlank()) {
            val now = System.currentTimeMillis()
            failedClientsByVideo.compute(videoId) { _, existing ->
                FailedClients(existing?.clients.orEmpty() + clientName, now)
            }
            TubeX.markStreamClientFailed(videoId, clientName, now)
        }
    }

    fun invalidateTrack(videoId: String) {
        streamCache.remove(videoId)
        inFlightResolves.remove(videoId)
    }

    fun resolveAsync(videoId: String): CompletableFuture<Result<ResolvedStream>> {
        getCachedStream(videoId)?.let { cached ->
            return CompletableFuture.completedFuture(Result.success(cached))
        }
        inFlightResolves[videoId]?.let { existing ->
            if (!existing.isDone) return existing
        }
        val future = CompletableFuture<Result<ResolvedStream>>()
        val previous = inFlightResolves.putIfAbsent(videoId, future)
        if (previous != null && !previous.isDone) {
            return previous
        }
        scope.launch {
            val result = runCatching { resolve(videoId) }
                .getOrElse { Result.failure(it) }
            inFlightResolves.remove(videoId, future)
            future.complete(result)
        }
        return future
    }

    fun prefetchAsync(videoId: String) {
        if (videoId.isBlank() || getCachedStream(videoId) != null) return
        resolveAsync(videoId)
    }

    suspend fun refreshSession() {
        streamCache.clear()
        rotateVisitorData()
        runCatching { TubeX.refreshAfterStreamRejection() }
        runCatching { cipherService?.refreshAfterStreamRejection() }
    }

    suspend fun resolve(videoId: String): Result<ResolvedStream> = withContext(Dispatchers.IO) {
        getCachedStream(videoId)?.let { return@withContext Result.success(it) }

        val vd = ensureVisitorData()
        if (!vd.isNullOrBlank()) {
            TubeX.visitorData = vd
            innerTube.visitorData = vd
        }

        val ext = ensureExtractor()

        // Try up to 2 passes: if first pass selects a client that hits a 1MB/tail 403 gate
        // (such as unauthenticated IOS), exclude that client and try the next healthy client.
        var fallbackStream: ResolvedStream? = null
        var lastError: Throwable? = null

        for (attempt in 0..2) {
            val excluded = failedClientsFor(videoId) + "WEB_REMIX"
            val hints = ContentHints().withStreamCapabilities(
                allowHls = false,
                allowSabr = false,
                allowBoundedRange = true
            )

            val extracted: ExtractedStream? = runCatching {
                ext.extract(
                    videoId = videoId,
                    hints = hints,
                    excludedClients = excluded,
                    audioQuality = AudioQuality.AUTO,
                    clientPlaybackNonce = generateClientPlaybackNonce()
                )
            }.onFailure { err ->
                lastError = err
                Log.w(TAG, "TubeX extract attempt $attempt failed for $videoId: ${err.message}")
            }.getOrNull()

            if (extracted == null) break

            val candidate = extracted.toResolvedStream(videoId)
            val ua = candidate.headers["User-Agent"].orEmpty().ifBlank { OkHttpDownloader.USER_AGENT }

            // Verify BOTH start and tail byte range so we don't accept a 1MB-truncated 403 stream
            val fullTrackPlayable = verifyStreamPlayable(
                url = candidate.streamUrl,
                userAgent = ua,
                contentLengthBytes = candidate.contentLengthBytes
            )

            if (fullTrackPlayable) {
                Log.i(TAG, "Resolved verified stream for $videoId via ${candidate.clientName} (itag=${extracted.itag})")
                streamCache[videoId] = candidate
                return@withContext Result.success(candidate)
            } else {
                Log.w(TAG, "Tail/range probe rejected ${candidate.clientName} for $videoId; trying another client")
                if (fallbackStream == null) {
                    fallbackStream = candidate
                }
                markClientFailed(videoId, candidate.clientName)
            }
        }

        // If every remaining client failed the tail probe, check if fallback passes at least byte 0
        fallbackStream?.let { fb ->
            val ua = fb.headers["User-Agent"].orEmpty().ifBlank { OkHttpDownloader.USER_AGENT }
            if (probeByteRange(fb.streamUrl, ua, 0L, 1023L)) {
                Log.w(TAG, "Using partial-probe fallback stream for $videoId via ${fb.clientName}")
                streamCache[videoId] = fb
                return@withContext Result.success(fb)
            }
        }

        // Final fallback to NewPipeExtractor (with range probe)
        val legacyFallback = YouTubeMusicClient.resolveStreamLegacy(videoId)
        if (legacyFallback.isSuccess) {
            val resolved = legacyFallback.getOrThrow()
            streamCache[videoId] = resolved
            return@withContext Result.success(resolved)
        }

        Result.failure(
            lastError
                ?: legacyFallback.exceptionOrNull()
                ?: StreamBlockedException("All stream sources returned HTTP 403 for $videoId")
        )
    }

    private suspend fun ensureExtractor(): InnerTubeExtractor {
        extractor?.let { return it }
        return initMutex.withLock {
            extractor?.let { return@withLock it }
            val remoteStore = RemotePlayerConfigStore(ktorClient, configRepository, logger)
            val cipher = YouTubeCipherService(ktorClient, remoteStore, logger)
            val configParser = YtConfigParserImpl(ktorClient, innerTube, remoteStore, logger)
            val created = InnerTubeExtractor(
                configParser = configParser,
                cipherService = cipher,
                innerTube = innerTube,
                tokenProvider = tokenProvider,
                logger = logger
            )
            cipherService = cipher
            extractor = created
            created
        }
    }

    private suspend fun ensureVisitorData(): String? {
        cachedVisitorData?.takeIf { it.isNotBlank() }?.let { return it }
        return rotateVisitorData()
    }

    private suspend fun rotateVisitorData(): String? = visitorMutex.withLock {
        val fetched = fetchFreshVisitorData()
        if (!fetched.isNullOrBlank()) {
            cachedVisitorData = fetched
            TubeX.visitorData = fetched
            innerTube.visitorData = fetched
        }
        cachedVisitorData
    }

    private suspend fun fetchFreshVisitorData(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val body = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", "1.20260707.12.00")
                        put("hl", "en")
                        put("gl", "US")
                    }
                }
            }.toString()

            val req = Request.Builder()
                .url(VISITOR_ID_URL)
                .post(body.toRequestBody(OkHttpDownloader.JSON_MEDIA_TYPE))
                .header("User-Agent", OkHttpDownloader.USER_AGENT)
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .build()

            OkHttpDownloader.instance.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) return@use null
                val root = json.parseToJsonElement(raw).jsonObject
                root["responseContext"]?.jsonObject?.get("visitorData")?.jsonPrimitive?.contentOrNull
            }
        }.onFailure {
            Log.w(TAG, "Failed to fetch visitorData: ${it.message}")
        }.getOrNull()
    }

    private fun verifyStreamPlayable(
        url: String,
        userAgent: String,
        contentLengthBytes: Long?
    ): Boolean {
        if (!probeByteRange(url, userAgent, 0L, 4095L)) return false
        if (contentLengthBytes != null && contentLengthBytes > 1_200_000L) {
            val tailStart = (contentLengthBytes - 4096L).coerceAtLeast(0L)
            val tailEnd = contentLengthBytes - 1L
            return probeByteRange(url, userAgent, tailStart, tailEnd)
        }
        return true
    }

    private fun probeByteRange(url: String, userAgent: String, start: Long, end: Long): Boolean {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", userAgent)
                .header("Range", "bytes=$start-$end")
                .build()
            probeHttpClient.newCall(req).execute().use { resp ->
                resp.code == 200 || resp.code == 206
            }
        }.getOrDefault(false)
    }

    private fun failedClientsFor(videoId: String): Set<String> {
        val now = System.currentTimeMillis()
        val entry = failedClientsByVideo[videoId] ?: return emptySet()
        if (now - entry.timestampMs > FAILURE_TTL_MS) {
            failedClientsByVideo.remove(videoId, entry)
            return emptySet()
        }
        return entry.clients
    }

    @OptIn(kotlin.time.ExperimentalTime::class)
    private fun ExtractedStream.toResolvedStream(videoId: String): ResolvedStream {
        val now = System.currentTimeMillis()
        val exp = expiresAt?.toEpochMilliseconds() ?: (now + 5 * 60 * 1000L)
        return ResolvedStream(
            trackId = videoId,
            streamUrl = audioUrl,
            mimeType = mimeType ?: "audio/mp4",
            bitrateKbps = ((bitrate ?: 128_000) / 1000).coerceAtLeast(64),
            expiresAtMs = exp,
            clientName = clientName,
            headers = headers,
            contentLengthBytes = contentLengthBytes,
            useBoundedRange = true
        )
    }
}

