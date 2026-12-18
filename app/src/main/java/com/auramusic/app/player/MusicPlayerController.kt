package com.auramusic.app.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.HttpDataSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.auramusic.app.data.model.PlaybackErrorCode
import com.auramusic.app.data.model.PlaybackProgress
import com.auramusic.app.data.model.Track
import com.auramusic.app.data.network.StreamBlockedException
import com.auramusic.app.data.network.YouTubeMusicClient
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val errorCode: PlaybackErrorCode? = null
)

class MusicPlayerController(
    private val context: Context,
    private val onTrackStarted: (Track) -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var radioJob: Job? = null
    private var errorDelayJob: Job? = null

    private var lastReportedTrackId: String? = null
    private var lastReportedAtMs: Long = 0L

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _progress = MutableStateFlow(PlaybackProgress())
    val progress: StateFlow<PlaybackProgress> = _progress.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (player.isPlaying || player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING) {
                errorDelayJob?.cancel()
            }
            val queueChanged = events.containsAny(
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION
            )
            syncFromPlayer(player, rebuildQueue = queueChanged)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            errorDelayJob?.cancel()
            mediaItem?.toTrack()?.let { track ->
                reportTrackStartedOnce(track)
            }
            controller?.let { syncFromPlayer(it, rebuildQueue = true) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val code = classifyPlaybackError(error)
            errorDelayJob?.cancel()
            errorDelayJob = scope.launch {
                // Give AuraPlaybackService time to perform automatic client failover on HTTP 403
                delay(2800L)
                val mc = controller
                if (mc != null && !mc.isPlaying && mc.playbackState != Player.STATE_BUFFERING) {
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorCode = code
                        )
                    }
                }
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, AuraPlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { mc ->
                    controller = mc
                    mc.addListener(playerListener)
                    syncFromPlayer(mc, rebuildQueue = true)
                    startProgressPolling()
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun release() {
        progressJob?.cancel()
        radioJob?.cancel()
        errorDelayJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        scope.cancel()
    }

    fun playTrack(track: Track, contextList: List<Track> = emptyList(), autoFetchRadio: Boolean = true) {
        val mc = controller ?: return
        _state.update { it.copy(errorCode = null, isBuffering = true) }
        _progress.value = PlaybackProgress(
            positionMs = 0L,
            durationMs = track.durationSeconds * 1000L
        )

        val targetQueue = if (contextList.isNotEmpty()) {
            val idx = contextList.indexOfFirst { it.id == track.id }
            if (idx >= 0) contextList else listOf(track) + contextList
        } else {
            listOf(track)
        }

        val startIndex = targetQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        // Reset dedupe when user explicitly picks a track so replaying the same song counts once
        if (lastReportedTrackId == track.id) {
            lastReportedTrackId = null
        }
        mc.setMediaItems(targetQueue.map { it.toMediaItem() }, startIndex, 0L)
        mc.prepare()
        mc.play()
        syncFromPlayer(mc, rebuildQueue = true)

        if (autoFetchRadio && targetQueue.size <= 1) {
            radioJob?.cancel()
            radioJob = scope.launch {
                val related = YouTubeMusicClient.getRelatedTracks(track.id)
                val currentMc = controller ?: return@launch
                if (currentMc.currentMediaItem?.mediaId == track.id && related.isNotEmpty()) {
                    val existingIds = (0 until currentMc.mediaItemCount)
                        .map { currentMc.getMediaItemAt(it).mediaId }
                        .toSet()
                    val toAppend = related.filter { it.id !in existingIds }
                    if (toAppend.isNotEmpty()) {
                        currentMc.addMediaItems(toAppend.map { it.toMediaItem() })
                        syncFromPlayer(currentMc, rebuildQueue = true)
                    }
                }
            }
        }
    }

    fun playNext(track: Track) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playTrack(track)
            return
        }
        val insertIndex = (mc.currentMediaItemIndex + 1).coerceAtMost(mc.mediaItemCount)
        mc.addMediaItem(insertIndex, track.toMediaItem())
        syncFromPlayer(mc, rebuildQueue = true)
    }

    fun addToQueue(track: Track) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playTrack(track)
            return
        }
        mc.addMediaItem(track.toMediaItem())
        syncFromPlayer(mc, rebuildQueue = true)
    }

    fun playQueueIndex(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            _state.update { it.copy(errorCode = null) }
            mc.seekToDefaultPosition(index)
            mc.prepare()
            mc.play()
            syncFromPlayer(mc, rebuildQueue = false)
        }
    }

    fun removeFromQueue(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.removeMediaItem(index)
            syncFromPlayer(mc, rebuildQueue = true)
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val mc = controller ?: return
        if (fromIndex in 0 until mc.mediaItemCount && toIndex in 0 until mc.mediaItemCount && fromIndex != toIndex) {
            mc.moveMediaItem(fromIndex, toIndex)
            syncFromPlayer(mc, rebuildQueue = true)
        }
    }

    fun clearUpcomingQueue() {
        val mc = controller ?: return
        val current = mc.currentMediaItemIndex
        if (current >= 0 && current + 1 < mc.mediaItemCount) {
            mc.removeMediaItems(current + 1, mc.mediaItemCount)
            syncFromPlayer(mc, rebuildQueue = true)
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.playbackState == Player.STATE_IDLE && mc.mediaItemCount > 0) {
            mc.prepare()
            mc.play()
        } else if (mc.isPlaying) {
            mc.pause()
        } else {
            mc.play()
        }
        syncFromPlayer(mc, rebuildQueue = false)
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) {
            _state.update { it.copy(errorCode = null) }
            mc.seekToNextMediaItem()
            mc.play()
        }
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3500L) {
            mc.seekTo(0L)
            _progress.update { it.copy(positionMs = 0L) }
        } else if (mc.hasPreviousMediaItem()) {
            _state.update { it.copy(errorCode = null) }
            mc.seekToPreviousMediaItem()
            mc.play()
        } else {
            mc.seekTo(0L)
            _progress.update { it.copy(positionMs = 0L) }
        }
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        mc.seekTo(clamped)
        _progress.update { it.copy(positionMs = clamped) }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
        syncFromPlayer(mc, rebuildQueue = false)
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncFromPlayer(mc, rebuildQueue = false)
    }

    fun clearError() {
        _state.update { it.copy(errorCode = null) }
    }

    private fun reportTrackStartedOnce(track: Track) {
        val now = System.currentTimeMillis()
        if (lastReportedTrackId == track.id && now - lastReportedAtMs < 2500L) {
            return
        }
        lastReportedTrackId = track.id
        lastReportedAtMs = now
        onTrackStarted(track)
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mc = controller
                if (mc != null && (mc.isPlaying || mc.playbackState == Player.STATE_BUFFERING)) {
                    val dur = mc.duration.takeIf { it > 0L }
                        ?: (_state.value.currentTrack?.durationSeconds?.times(1000L) ?: 0L)
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val prev = _progress.value
                    if (prev.positionMs != pos || prev.durationMs != dur) {
                        _progress.value = PlaybackProgress(positionMs = pos, durationMs = dur)
                    }
                }
                delay(300L)
            }
        }
    }

    private fun syncFromPlayer(player: Player, rebuildQueue: Boolean) {
        val currentIdx = player.currentMediaItemIndex
        val currentTrack = player.currentMediaItem?.toTrack()
        val durationMs = player.duration.takeIf { it > 0L }
            ?: (currentTrack?.durationSeconds?.times(1000L) ?: 0L)
        val positionMs = player.currentPosition.coerceAtLeast(0L)

        _progress.value = PlaybackProgress(
            positionMs = positionMs,
            durationMs = durationMs
        )

        val shouldRebuild = rebuildQueue || _state.value.queue.size != player.mediaItemCount
        val nextQueue = if (shouldRebuild) {
            (0 until player.mediaItemCount).mapNotNull { idx ->
                player.getMediaItemAt(idx).toTrack()
            }
        } else {
            _state.value.queue
        }

        _state.update { prev ->
            prev.copy(
                currentTrack = currentTrack,
                queue = nextQueue,
                currentIndex = currentIdx,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode
            )
        }
    }

    private fun classifyPlaybackError(error: PlaybackException): PlaybackErrorCode {
        var cur: Throwable? = error
        var depth = 0
        while (cur != null && depth < 12) {
            if (cur is StreamBlockedException) return PlaybackErrorCode.STREAM_BLOCKED_403
            if (cur is HttpDataSource.InvalidResponseCodeException) {
                if (cur.responseCode == 403 || cur.responseCode == 410) {
                    return PlaybackErrorCode.STREAM_BLOCKED_403
                }
            }
            if (cur is IOException && cur.message?.contains("resolve", ignoreCase = true) == true) {
                return PlaybackErrorCode.STREAM_RESOLVE_FAILED
            }
            cur = cur.cause
            depth++
        }
        return PlaybackErrorCode.GENERIC
    }

    companion object {
        private const val EXTRA_DURATION_SEC = "duration_sec"
        private const val EXTRA_THUMB = "thumb_url"
        private const val EXTRA_HIGH_RES_THUMB = "high_res_thumb_url"
        private const val EXTRA_ALBUM = "album_name"

        private fun Track.toMediaItem(): MediaItem {
            val extras = Bundle().apply {
                putLong(EXTRA_DURATION_SEC, durationSeconds)
                putString(EXTRA_THUMB, thumbnailUrl)
                putString(EXTRA_HIGH_RES_THUMB, bestArtworkUrl)
                album?.let { putString(EXTRA_ALBUM, it) }
            }
            val metadata = MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(Uri.parse(bestArtworkUrl))
                .setExtras(extras)
                .build()

            return MediaItem.Builder()
                .setMediaId(id)
                .setUri(AuraPlaybackService.streamUriFor(id))
                .setMediaMetadata(metadata)
                .build()
        }

        private fun MediaItem.toTrack(): Track? {
            if (mediaId.isBlank()) return null
            val meta = mediaMetadata
            val extras = meta.extras
            return Track(
                id = mediaId,
                title = meta.title?.toString().orEmpty().ifBlank { "Untitled" },
                artist = meta.artist?.toString().orEmpty().ifBlank { "Unknown Artist" },
                album = extras?.getString(EXTRA_ALBUM) ?: meta.albumTitle?.toString(),
                durationSeconds = extras?.getLong(EXTRA_DURATION_SEC, 0L) ?: 0L,
                thumbnailUrl = extras?.getString(EXTRA_THUMB) ?: meta.artworkUri?.toString().orEmpty(),
                highResThumbnailUrl = extras?.getString(EXTRA_HIGH_RES_THUMB) ?: meta.artworkUri?.toString().orEmpty()
            )
        }
    }
}
