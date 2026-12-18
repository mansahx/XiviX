package com.auramusic.app.data.download

import android.content.Context
import android.util.Log
import com.auramusic.app.data.model.DownloadedTrack
import com.auramusic.app.data.model.Track
import com.auramusic.app.data.network.OkHttpDownloader
import com.auramusic.app.data.network.StreamResolver
import com.auramusic.app.data.storage.LocalLibraryStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

enum class DownloadOutcome {
    SUCCESS,
    ALREADY_DOWNLOADED,
    CANCELLED,
    INCOMPLETE,
    FAILED
}

sealed interface DownloadItemState {
    data class Downloading(val progress: Float) : DownloadItemState
    data class Downloaded(val filePath: String, val sizeBytes: Long) : DownloadItemState
    data class Failed(val outcome: DownloadOutcome) : DownloadItemState
}

class IncompleteDownloadException(val writtenBytes: Long, val expectedBytes: Long) :
    IOException("Incomplete download: $writtenBytes / $expectedBytes bytes")

class TrackDownloadManager(
    private val context: Context,
    private val store: LocalLibraryStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeCalls = ConcurrentHashMap<String, Call>()

    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }

    private val _downloadedTracks = MutableStateFlow<List<DownloadedTrack>>(emptyList())
    val downloadedTracks: StateFlow<List<DownloadedTrack>> = _downloadedTracks.asStateFlow()

    private val _states = MutableStateFlow<Map<String, DownloadItemState>>(emptyMap())
    val states: StateFlow<Map<String, DownloadItemState>> = _states.asStateFlow()

    init {
        val saved = store.getDownloadedTracks()
        _downloadedTracks.value = saved
        _states.value = saved.associate {
            it.track.id to DownloadItemState.Downloaded(it.filePath, it.fileSizeBytes)
        }
    }

    fun isDownloaded(trackId: String): Boolean {
        return findLocalFile(context, trackId) != null
    }

    fun downloadTrack(track: Track, onComplete: (DownloadOutcome) -> Unit = {}) {
        if (activeJobs[track.id]?.isActive == true) return
        if (isDownloaded(track.id)) {
            onComplete(DownloadOutcome.ALREADY_DOWNLOADED)
            return
        }

        val job = scope.launch {
            _states.update { it + (track.id to DownloadItemState.Downloading(0.02f)) }
            var tempFile: File? = null
            try {
                val resolved = StreamResolver.resolve(track.id).getOrThrow()
                currentCoroutineContext().ensureActive()

                val ext = if (resolved.mimeType.contains("webm", ignoreCase = true)) "webm" else "m4a"
                val finalFile = File(downloadsDir, "${track.id}.$ext")
                tempFile = File(downloadsDir, "${track.id}.$ext.tmp")
                if (tempFile.exists()) tempFile.delete()

                val ua = resolved.headers["User-Agent"].orEmpty().ifBlank { OkHttpDownloader.USER_AGENT }
                val result = downloadChunkedToFile(
                    trackId = track.id,
                    url = resolved.streamUrl,
                    userAgent = ua,
                    extraHeaders = resolved.headers,
                    expectedTotal = resolved.contentLengthBytes,
                    targetFile = tempFile,
                    onProgress = { progress ->
                        _states.update { it + (track.id to DownloadItemState.Downloading(progress)) }
                    }
                )

                currentCoroutineContext().ensureActive()

                if (result.writtenBytes <= 0L) {
                    throw IncompleteDownloadException(0L, result.expectedBytes)
                }
                if (result.expectedBytes > 0L && result.writtenBytes < result.expectedBytes) {
                    throw IncompleteDownloadException(result.writtenBytes, result.expectedBytes)
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }
                tempFile = null

                val entry = DownloadedTrack(
                    track = track,
                    filePath = finalFile.absolutePath,
                    fileSizeBytes = finalFile.length(),
                    downloadedAtMs = System.currentTimeMillis()
                )
                val updatedList = listOf(entry) + _downloadedTracks.value.filterNot { it.track.id == track.id }
                store.saveDownloadedTracks(updatedList)
                _downloadedTracks.value = updatedList
                _states.update {
                    it + (track.id to DownloadItemState.Downloaded(finalFile.absolutePath, finalFile.length()))
                }
                onComplete(DownloadOutcome.SUCCESS)
            } catch (ce: CancellationException) {
                tempFile?.delete()
                _states.update { it - track.id }
                onComplete(DownloadOutcome.CANCELLED)
                throw ce
            } catch (ie: IncompleteDownloadException) {
                Log.e(TAG, "Truncated download for ${track.id}: ${ie.message}")
                tempFile?.delete()
                _states.update { it + (track.id to DownloadItemState.Failed(DownloadOutcome.INCOMPLETE)) }
                onComplete(DownloadOutcome.INCOMPLETE)
            } catch (e: Exception) {
                Log.e(TAG, "Download failed for ${track.id}", e)
                tempFile?.delete()
                _states.update { it + (track.id to DownloadItemState.Failed(DownloadOutcome.FAILED)) }
                onComplete(DownloadOutcome.FAILED)
            } finally {
                activeCalls.remove(track.id)
                activeJobs.remove(track.id)
            }
        }
        activeJobs[track.id] = job
    }

    fun cancelDownload(trackId: String) {
        activeCalls.remove(trackId)?.cancel()
        activeJobs.remove(trackId)?.cancel()
        _states.update { stateMap ->
            if (stateMap[trackId] is DownloadItemState.Downloading) stateMap - trackId else stateMap
        }
    }

    fun deleteDownload(trackId: String) {
        cancelDownload(trackId)
        findLocalFile(context, trackId)?.delete()
        val updated = _downloadedTracks.value.filterNot { it.track.id == trackId }
        store.saveDownloadedTracks(updated)
        _downloadedTracks.value = updated
        _states.update { it - trackId }
    }

    fun clearAllDownloads() {
        activeCalls.values.forEach { it.cancel() }
        activeCalls.clear()
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        downloadsDir.listFiles()?.forEach { it.delete() }
        store.saveDownloadedTracks(emptyList())
        _downloadedTracks.value = emptyList()
        _states.value = emptyMap()
    }

    private data class ChunkDownloadResult(
        val writtenBytes: Long,
        val expectedBytes: Long
    )

    private suspend fun downloadChunkedToFile(
        trackId: String,
        url: String,
        userAgent: String,
        extraHeaders: Map<String, String>,
        expectedTotal: Long?,
        targetFile: File,
        onProgress: (Float) -> Unit
    ): ChunkDownloadResult {
        val client = OkHttpDownloader.instance.client
        var totalSize = expectedTotal ?: -1L
        var offset = 0L
        val chunkSize = 512L * 1024L

        FileOutputStream(targetFile).use { output ->
            val buffer = ByteArray(16 * 1024)
            while (currentCoroutineContext().isActive) {
                currentCoroutineContext().ensureActive()

                val end = if (totalSize > 0L) {
                    minOf(offset + chunkSize - 1L, totalSize - 1L)
                } else {
                    offset + chunkSize - 1L
                }
                if (totalSize > 0L && offset >= totalSize) break

                val reqBuilder = Request.Builder()
                    .url(url)
                    .get()
                    .header("User-Agent", userAgent)
                    .header("Range", "bytes=$offset-$end")

                extraHeaders.forEach { (k, v) ->
                    if (!k.equals("Range", ignoreCase = true)) {
                        reqBuilder.header(k, v)
                    }
                }

                val call = client.newCall(reqBuilder.build())
                activeCalls[trackId] = call
                try {
                    call.execute().use { resp ->
                        if (resp.code != 200 && resp.code != 206) {
                            throw IOException("HTTP ${resp.code}")
                        }

                        val contentRange = resp.header("Content-Range")
                        if (contentRange != null) {
                            val parsedTotal = CONTENT_RANGE_REGEX.find(contentRange)?.groupValues?.getOrNull(1)?.toLongOrNull()
                            if (parsedTotal != null && parsedTotal > 0L) {
                                totalSize = parsedTotal
                            }
                        } else if (resp.code == 200) {
                            val cl = resp.header("Content-Length")?.toLongOrNull()
                            if (cl != null && cl > 0L) totalSize = cl
                        }

                        val bodyStream = resp.body?.byteStream() ?: throw IOException("Empty response body")
                        var chunkBytes = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = bodyStream.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            offset += read
                            chunkBytes += read
                            if (totalSize > 0L) {
                                onProgress((offset.toFloat() / totalSize.toFloat()).coerceIn(0.02f, 0.99f))
                            }
                        }

                        if (resp.code == 200) {
                            if (totalSize > 0L && offset < totalSize) {
                                throw IncompleteDownloadException(offset, totalSize)
                            }
                            return ChunkDownloadResult(offset, totalSize)
                        }
                        if (chunkBytes == 0L) {
                            break
                        }
                        if (totalSize > 0L && offset >= totalSize) {
                            return ChunkDownloadResult(offset, totalSize)
                        }
                        if (totalSize <= 0L && chunkBytes < chunkSize) {
                            return ChunkDownloadResult(offset, totalSize)
                        }
                    }
                } finally {
                    activeCalls.remove(trackId, call)
                }
            }
        }
        return ChunkDownloadResult(offset, totalSize)
    }

    companion object {
        private const val TAG = "TrackDownloadManager"
        private val CONTENT_RANGE_REGEX = Regex("""bytes\s+\d+-\d+/(\d+)""", RegexOption.IGNORE_CASE)

        fun findLocalFile(context: Context, trackId: String): File? {
            val dir = File(context.filesDir, "downloads")
            if (!dir.exists()) return null
            val candidates = listOf("m4a", "webm", "opus", "mp4")
            for (ext in candidates) {
                val f = File(dir, "$trackId.$ext")
                if (f.exists() && f.length() > 1024L) return f
            }
            return null
        }

        fun formatBytes(bytes: Long): String {
            return when {
                bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
                bytes >= 1024L -> "%d KB".format(bytes / 1024L)
                else -> "$bytes B"
            }
        }
    }
}
