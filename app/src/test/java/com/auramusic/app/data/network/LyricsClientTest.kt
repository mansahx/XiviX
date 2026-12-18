package com.auramusic.app.data.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsClientTest {

    @Test
    fun parseLrc_parsesTimestampsAndSortsLines() {
        val raw = """
            [00:12.50] Second line
            [00:05.5] First line
            [01:02.125] Third line
            [ar:Artist Metadata]
            [00:20] Fourth line without fraction
        """.trimIndent()

        val lines = LyricsClient.parseLrc(raw)
        assertEquals(4, lines.size)

        assertEquals(5_500L, lines[0].timeMs)
        assertEquals("First line", lines[0].text)

        assertEquals(12_500L, lines[1].timeMs)
        assertEquals("Second line", lines[1].text)

        assertEquals(20_000L, lines[2].timeMs)
        assertEquals("Fourth line without fraction", lines[2].text)

        assertEquals(62_125L, lines[3].timeMs)
        assertEquals("Third line", lines[3].text)
    }

    @Test
    fun parseLrc_handlesBlankOrNullInput() {
        assertTrue(LyricsClient.parseLrc(null).isEmpty())
        assertTrue(LyricsClient.parseLrc("   \n  ").isEmpty())
    }

    @Test
    fun trackLyrics_activeIndexAndLineFollowPosition() {
        val lyrics = TrackLyrics(
            syncedLines = listOf(
                LyricLine(5_000L, "Line one"),
                LyricLine(10_000L, "Line two"),
                LyricLine(20_000L, "Line three")
            )
        )

        assertEquals(-1, lyrics.activeIndexAt(1_000L))
        assertEquals(0, lyrics.activeIndexAt(5_000L))
        assertEquals("Line one", lyrics.activeLineAt(5_000L))
        assertEquals(1, lyrics.activeIndexAt(10_500L))
        assertEquals("Line two", lyrics.activeLineAt(10_500L))
        assertEquals(2, lyrics.activeIndexAt(25_000L))
        assertEquals("Line three", lyrics.activeLineAt(25_000L))
    }

    @Test
    fun cleanTrackTitle_stripsPipeDashBracketsAndParentheses() {
        assertEquals("Evaluasi", LyricsClient.cleanTrackTitle("Evaluasi - Official Music Video"))
        assertEquals("Ropang", LyricsClient.cleanTrackTitle("Ropang | Denny Caknan | Official MV"))
        assertEquals("The Village", LyricsClient.cleanTrackTitle("The Village - 2015 Remaster"))
        assertEquals("Satu Bulan", LyricsClient.cleanTrackTitle("Satu Bulan [Official Lyrics Video]"))
        assertEquals("Blinding Lights", LyricsClient.cleanTrackTitle("Blinding Lights (Official Audio)"))
        assertEquals("Song Name", LyricsClient.cleanTrackTitle("Song Name feat. Someone Else"))
    }

    @Test
    fun cleanArtistName_stripsTopicVevoAndMultiArtists() {
        assertEquals("Hindia", LyricsClient.cleanArtistName("Hindia - Topic"))
        assertEquals("The Weeknd", LyricsClient.cleanArtistName("The WeekndVEVO"))
        assertEquals("Denny Caknan", LyricsClient.cleanArtistName("Denny Caknan, NDX A.K.A."))
        assertEquals("Tulus", LyricsClient.cleanArtistName("Tulus & Raisa"))
        assertEquals("Nadin Amizah", LyricsClient.cleanArtistName("Nadin Amizah feat. Sal Priadi"))
    }

    @Test
    fun selectBestCandidate_prefersClosestDurationAndSyncedLyrics() {
        val wrongDuration = LrcLibCandidate(
            trackName = "Evaluasi",
            artistName = "Hindia",
            durationSeconds = 95.0,
            syncedLyrics = "[00:01.00] Wrong cover",
            plainLyrics = "Wrong cover"
        )
        val exactMatch = LrcLibCandidate(
            trackName = "Evaluasi",
            artistName = "Hindia",
            durationSeconds = 194.0,
            syncedLyrics = "[00:01.00] Exact song",
            plainLyrics = "Exact song"
        )

        val picked = LyricsClient.selectBestCandidate(
            candidates = listOf(wrongDuration, exactMatch),
            expectedTitle = "Evaluasi",
            expectedArtist = "Hindia",
            durationSeconds = 195L
        )

        assertNotNull(picked)
        assertEquals(exactMatch, picked)
    }

    @Test
    fun selectBestCandidate_rejectsFarDurationWhenTitleOnly() {
        val wrongSong = LrcLibCandidate(
            trackName = "Evaluasi",
            artistName = "Completely Different Artist",
            durationSeconds = 300.0,
            syncedLyrics = "[00:01.00] Different track",
            plainLyrics = "Different track"
        )

        val picked = LyricsClient.selectBestCandidate(
            candidates = listOf(wrongSong),
            expectedTitle = "Evaluasi",
            expectedArtist = "",
            durationSeconds = 195L,
            requireCloseDuration = true
        )

        assertNull(picked)
    }
}

