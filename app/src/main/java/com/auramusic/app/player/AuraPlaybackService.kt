package com.auramusic.app.player

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.extractor.mp4.FragmentedMp4Extractor
import androidx.media3.extractor.mp4.Mp4Extractor
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.auramusic.app.MainActivity
import com.auramusic.app.data.download.TrackDownloadManager
import com.auramusic.app.data.network.OkHttpDownloader
import com.auramusic.app.data.network.StreamResolver
import com.auramusic.app.data.network.YouTubeMusicClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

@OptIn(UnstableApi::class)
class AuraPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val activeClientByVideo = ConcurrentHashMap<String, String>()
    private val retryCountByVideo = ConcurrentHashMap<String, Int>()

    override fun onCreate() {
        super.onCreate()
        YouTubeMusicClient.init()
        StreamResolver.initialize(this)
        StreamResolver.prewarmAsync()

        val okHttpFactory = OkHttpDataSource.Factory(OkHttpDownloader.instance.client)
        val boundedHttpFactory = BoundedRangeDataSource.Factory(okHttpFactory)
        // DefaultDataSource transparently supports both local file:// downloads and bounded HTTP streams
        val mixedSourceFactory = DefaultDataSource.Factory(this, boundedHttpFactory)

        val resolvingFactory = ResolvingDataSource.Factory(mixedSourceFactory) { dataSpec: DataSpec ->
            val uri = dataSpec.uri
            if (uri.scheme == STREAM_SCHEME && uri.host == STREAM_HOST) {
                val videoId = uri.lastPathSegment
                    ?: throw IOException("Missing track videoId in URI: $uri")

                // 1. Offline-first: play directly from local download if available
                val localFile = TrackDownloadManager.findLocalFile(this, videoId)
                if (localFile != null) {
                    activeClientByVideo[videoId] = "LOCAL_FILE"
                    return@Factory dataSpec.withUri(Uri.fromFile(localFile))
                }

                // 2. Online streaming via TubeX + BotGuard PoToken (async resolution without runBlocking)
                val resolvedResult = try {
                    StreamResolver.resolveAsync(videoId).get(RESOLVE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw IOException("Stream resolution interrupted", e)
                } catch (e: TimeoutException) {
                    throw IOException("Stream resolution timed out", e)
                } catch (e: ExecutionException) {
                    throw IOException("Stream resolution failed", e.cause ?: e)
                }

                val resolved = resolvedResult.getOrElse { err ->
                    Log.e(TAG, "Failed to resolve stream for $videoId", err)
                    if (err is IOException) throw err
                    throw IOException("Failed to resolve audio stream", err)
                }

                activeClientByVideo[videoId] = resolved.clientName

                val requestHeaders = buildMap {
                    putAll(dataSpec.httpRequestHeaders)
                    putAll(resolved.headers)
                }

                dataSpec.withUri(Uri.parse(resolved.streamUrl))
                    .buildUpon()
                    .setHttpRequestHeaders(requestHeaders)
                    .build()
            } else {
                dataSpec
            }
        }

        val extractorsFactory = ExtractorsFactory {
            arrayOf(
                MatroskaExtractor(DefaultSubtitleParserFactory()),
                FragmentedMp4Extractor(DefaultSubtitleParserFactory()),
                Mp4Extractor(DefaultSubtitleParserFactory())
            )
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(resolvingFactory, extractorsFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val nextIndex = player.currentMediaItemIndex + 1
                if (nextIndex in 0 until player.mediaItemCount) {
                    val nextId = player.getMediaItemAt(nextIndex).mediaId
                    if (nextId.isNotBlank() && TrackDownloadManager.findLocalFile(this@AuraPlaybackService, nextId) == null) {
                        StreamResolver.prefetchAsync(nextId)
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val mediaId = player.currentMediaItem?.mediaId
                    if (!mediaId.isNullOrBlank()) {
                        retryCountByVideo.remove(mediaId)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val httpStatus = findHttpStatusCode(error)
                val mediaId = player.currentMediaItem?.mediaId
                if (mediaId.isNullOrBlank()) return

                if (httpStatus == 403 || httpStatus == 410 || httpStatus == 404) {
                    val attempts = retryCountByVideo.getOrDefault(mediaId, 0)
                    if (attempts < MAX_AUTO_RETRIES) {
                        retryCountByVideo[mediaId] = attempts + 1
                        val failedClient = activeClientByVideo[mediaId].orEmpty()
                        val resumeIndex = player.currentMediaItemIndex
                        val resumePos = player.currentPosition.coerceAtLeast(0L)
                        Log.w(
                            TAG,
                            "HTTP $httpStatus on $mediaId (client=$failedClient), auto-retry ${attempts + 1}/$MAX_AUTO_RETRIES"
                        )
                        StreamResolver.markClientFailed(mediaId, failedClient)

                        serviceScope.launch {
                            if (attempts >= 1) {
                                StreamResolver.refreshSession()
                            }
                            if (player.currentMediaItemIndex == resumeIndex &&
                                player.currentMediaItem?.mediaId == mediaId
                            ) {
                                player.seekTo(resumeIndex, resumePos)
                                player.prepare()
                                player.play()
                            }
                        }
                    } else {
                        Log.e(TAG, "Exhausted $MAX_AUTO_RETRIES failover retries for $mediaId (HTTP $httpStatus)")
                    }
                }
            }
        })

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    private fun findHttpStatusCode(throwable: Throwable?): Int? {
        var cur: Throwable? = throwable
        var depth = 0
        while (cur != null && depth < 12) {
            if (cur is HttpDataSource.InvalidResponseCodeException) {
                return cur.responseCode
            }
            cur = cur.cause
            depth++
        }
        return null
    }

    companion object {
        private const val TAG = "AuraPlaybackService"
        private const val MAX_AUTO_RETRIES = 3
        private const val RESOLVE_TIMEOUT_SECONDS = 25L
        const val STREAM_SCHEME = "auramusic"
        const val STREAM_HOST = "track"

        fun streamUriFor(videoId: String): Uri =
            Uri.parse("$STREAM_SCHEME://$STREAM_HOST/$videoId")
    }
}
