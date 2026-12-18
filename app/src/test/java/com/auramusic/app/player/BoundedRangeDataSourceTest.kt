package com.auramusic.app.player

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito
import java.io.ByteArrayOutputStream

@androidx.media3.common.util.UnstableApi
class BoundedRangeDataSourceTest {

    private class FakeRangeDataSource(
        private val payload: ByteArray,
        private val supportRange: Boolean = true
    ) : DataSource {
        val openedSpecs = mutableListOf<DataSpec>()
        private var currentUri: Uri? = null
        private var pos = 0
        private var endExclusive = 0
        private var headers: Map<String, List<String>> = emptyMap()

        override fun addTransferListener(transferListener: TransferListener) = Unit

        override fun open(dataSpec: DataSpec): Long {
            openedSpecs.add(dataSpec)
            currentUri = dataSpec.uri
            if (!supportRange) {
                pos = 0
                endExclusive = payload.size
                headers = mapOf("Content-Length" to listOf(payload.size.toString()))
                return payload.size.toLong()
            }

            val start = dataSpec.position.toInt().coerceIn(0, payload.size)
            val len = if (dataSpec.length == C.LENGTH_UNSET.toLong()) {
                payload.size - start
            } else {
                dataSpec.length.toInt().coerceAtMost(payload.size - start)
            }
            pos = start
            endExclusive = start + len
            headers = if (len > 0) {
                mapOf("Content-Range" to listOf("bytes $start-${endExclusive - 1}/${payload.size}"))
            } else {
                emptyMap()
            }
            return len.toLong()
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (pos >= endExclusive) return C.RESULT_END_OF_INPUT
            val count = minOf(length, endExclusive - pos)
            System.arraycopy(payload, pos, buffer, offset, count)
            pos += count
            return count
        }

        override fun getUri(): Uri? = currentUri

        override fun getResponseHeaders(): Map<String, List<String>> = headers

        override fun close() {
            pos = endExclusive
        }
    }

    private fun readAll(ds: DataSource, spec: DataSpec): ByteArray {
        ds.open(spec)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (true) {
            val n = ds.read(buf, 0, buf.size)
            if (n == C.RESULT_END_OF_INPUT) break
            out.write(buf, 0, n)
        }
        ds.close()
        return out.toByteArray()
    }

    private fun mockUri(): Uri = Mockito.mock(Uri::class.java)

    @Test
    fun openEndedRead_fetchesPayloadAcrossMultipleBoundedChunks() {
        val total = ByteArray(2600) { (it % 251).toByte() }
        val upstream = FakeRangeDataSource(total, supportRange = true)
        val bounded = BoundedRangeDataSource(upstream, chunkSizeBytes = 1000L)

        val spec = DataSpec.Builder()
            .setUri(mockUri())
            .setPosition(0L)
            .setLength(C.LENGTH_UNSET.toLong())
            .build()

        val actual = readAll(bounded, spec)

        assertArrayEquals(total, actual)
        // 2600 bytes with 1000-byte chunks => 3 upstream requests (1000, 1000, 600)
        assertEquals(3, upstream.openedSpecs.size)
        assertEquals(0L, upstream.openedSpecs[0].position)
        assertEquals(1000L, upstream.openedSpecs[0].length)
        assertEquals(1000L, upstream.openedSpecs[1].position)
        assertEquals(1000L, upstream.openedSpecs[1].length)
        assertEquals(2000L, upstream.openedSpecs[2].position)
        assertEquals(600L, upstream.openedSpecs[2].length)
    }

    @Test
    fun seekFromMiddle_readsRemainingBytesAccurately() {
        val total = ByteArray(3000) { ((it * 7) % 256).toByte() }
        val upstream = FakeRangeDataSource(total, supportRange = true)
        val bounded = BoundedRangeDataSource(upstream, chunkSizeBytes = 512L)

        val startPos = 1234L
        val spec = DataSpec.Builder()
            .setUri(mockUri())
            .setPosition(startPos)
            .setLength(C.LENGTH_UNSET.toLong())
            .build()

        val actual = readAll(bounded, spec)
        assertArrayEquals(total.copyOfRange(startPos.toInt(), total.size), actual)
        assertTrue(upstream.openedSpecs.size >= 4)
    }

    @Test
    fun smallBoundedRead_passesThroughDirectlyInSingleRequest() {
        val total = ByteArray(2048) { it.toByte() }
        val upstream = FakeRangeDataSource(total, supportRange = true)
        val bounded = BoundedRangeDataSource(upstream, chunkSizeBytes = 1024L)

        val spec = DataSpec.Builder()
            .setUri(mockUri())
            .setPosition(100L)
            .setLength(256L)
            .build()

        val actual = readAll(bounded, spec)
        assertArrayEquals(total.copyOfRange(100, 356), actual)
        assertEquals(1, upstream.openedSpecs.size)
        assertEquals(256L, upstream.openedSpecs[0].length)
    }

    @Test
    fun serverIgnoringRangeHeader_readsFullStreamOnceWithoutLooping() {
        val total = ByteArray(2500) { ((it * 3) % 256).toByte() }
        val upstream = FakeRangeDataSource(total, supportRange = false)
        val bounded = BoundedRangeDataSource(upstream, chunkSizeBytes = 1000L)

        val spec = DataSpec.Builder()
            .setUri(mockUri())
            .setPosition(0L)
            .setLength(C.LENGTH_UNSET.toLong())
            .build()

        val actual = readAll(bounded, spec)
        assertArrayEquals(total, actual)
        assertEquals(1, upstream.openedSpecs.size)
    }
}

