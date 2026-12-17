package com.auramusic.app.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import java.io.IOException

/**
 * Wraps an HTTP DataSource so open-ended reads are fetched as sequential bounded byte-range
 * chunks (e.g. 512 KB per request). YouTube's googlevideo CDN frequently returns HTTP 403 for
 * open-ended GET requests while serving bounded Range requests cleanly with HTTP 206.
 */
@OptIn(UnstableApi::class)
class BoundedRangeDataSource(
    private val upstream: DataSource,
    private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES
) : DataSource {

    class Factory(
        private val upstreamFactory: DataSource.Factory,
        private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            BoundedRangeDataSource(upstreamFactory.createDataSource(), chunkSizeBytes)
    }

    private var baseDataSpec: DataSpec? = null
    private var currentPosition: Long = 0L
    private var requestedLength: Long = C.LENGTH_UNSET.toLong()
    private var knownTotalLength: Long = C.LENGTH_UNSET.toLong()
    private var bytesReadFromRequest: Long = 0L
    private var upstreamOpened: Boolean = false
    private var serverIgnoredRange: Boolean = false

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    @Throws(IOException::class)
    override fun open(dataSpec: DataSpec): Long {
        baseDataSpec = dataSpec
        currentPosition = dataSpec.position
        requestedLength = dataSpec.length
        knownTotalLength = C.LENGTH_UNSET.toLong()
        bytesReadFromRequest = 0L
        serverIgnoredRange = false

        // Small bounded reads (e.g. probing header/index boxes) pass through directly
        if (dataSpec.length != C.LENGTH_UNSET.toLong() && dataSpec.length <= chunkSizeBytes) {
            upstreamOpened = true
            val openedLen = upstream.open(dataSpec)
            serverIgnoredRange = true
            return openedLen
        }

        if (!openNextChunk()) {
            return 0L
        }

        return when {
            requestedLength != C.LENGTH_UNSET.toLong() -> requestedLength
            knownTotalLength != C.LENGTH_UNSET.toLong() ->
                (knownTotalLength - dataSpec.position).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }
    }

    @Throws(IOException::class)
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        while (true) {
            if (!upstreamOpened) return C.RESULT_END_OF_INPUT
            val readBytes = upstream.read(buffer, offset, length)
            if (readBytes != C.RESULT_END_OF_INPUT) {
                currentPosition += readBytes
                bytesReadFromRequest += readBytes
                return readBytes
            }

            if (serverIgnoredRange) {
                return C.RESULT_END_OF_INPUT
            }

            closeUpstreamQuietly()
            if (!openNextChunk()) {
                return C.RESULT_END_OF_INPUT
            }
        }
    }

    override fun getUri(): Uri? = upstream.uri ?: baseDataSpec?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    @Throws(IOException::class)
    override fun close() {
        baseDataSpec = null
        closeUpstreamQuietly()
    }

    @Throws(IOException::class)
    private fun openNextChunk(): Boolean {
        val spec = baseDataSpec ?: return false

        val remainingByRequest = if (requestedLength != C.LENGTH_UNSET.toLong()) {
            requestedLength - bytesReadFromRequest
        } else {
            Long.MAX_VALUE
        }
        if (remainingByRequest <= 0L) return false

        val remainingByTotal = if (knownTotalLength != C.LENGTH_UNSET.toLong()) {
            knownTotalLength - currentPosition
        } else {
            Long.MAX_VALUE
        }
        if (remainingByTotal <= 0L) return false

        val nextChunkLen = minOf(chunkSizeBytes, remainingByRequest, remainingByTotal)
        if (nextChunkLen <= 0L) return false

        val chunkSpec = spec.buildUpon()
            .setPosition(currentPosition)
            .setLength(nextChunkLen)
            .build()

        val openedLen = upstream.open(chunkSpec)
        upstreamOpened = true

        // Parse Content-Range: bytes <start>-<end>/<total>
        val contentRange = findHeaderIgnoreCase(upstream.responseHeaders, "Content-Range")
        val parsedTotal = parseContentRangeTotal(contentRange)
        if (parsedTotal != null && parsedTotal > 0L) {
            knownTotalLength = parsedTotal
        } else if (contentRange == null) {
            // Server ignored Range header and returned 200 OK full stream
            serverIgnoredRange = true
            if (openedLen != C.LENGTH_UNSET.toLong() && currentPosition == 0L) {
                knownTotalLength = openedLen
            }
        }

        return true
    }

    private fun closeUpstreamQuietly() {
        if (upstreamOpened) {
            upstreamOpened = false
            runCatching { upstream.close() }
        }
    }

    companion object {
        const val DEFAULT_CHUNK_SIZE_BYTES = 512L * 1024L
        private val CONTENT_RANGE_REGEX = Regex("""bytes\s+\d+-\d+/(\d+)""", RegexOption.IGNORE_CASE)

        private fun findHeaderIgnoreCase(headers: Map<String, List<String>>, name: String): String? {
            return headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()
        }

        private fun parseContentRangeTotal(header: String?): Long? {
            if (header.isNullOrBlank()) return null
            return CONTENT_RANGE_REGEX.find(header)?.groupValues?.getOrNull(1)?.toLongOrNull()
        }
    }
}

