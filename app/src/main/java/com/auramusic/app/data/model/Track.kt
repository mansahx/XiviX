package com.auramusic.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationSeconds: Long = 0L,
    val thumbnailUrl: String = "",
    val highResThumbnailUrl: String = "",
    val subtitleMeta: String? = null
) {
    val youtubeUrl: String
        get() = "https://www.youtube.com/watch?v=$id"

    val bestArtworkUrl: String
        get() = when {
            highResThumbnailUrl.isNotBlank() -> highResThumbnailUrl
            thumbnailUrl.isNotBlank() -> upgradeThumbnailUrl(thumbnailUrl)
            else -> "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        }

    val formattedDuration: String
        get() = formatDurationSeconds(durationSeconds)

    val displaySubtitle: String
        get() = buildString {
            append(artist)
            if (!subtitleMeta.isNullOrBlank()) {
                append(" • ")
                append(subtitleMeta)
            }
            if (formattedDuration.isNotBlank()) {
                append(" • ")
                append(formattedDuration)
            }
        }

    companion object {
        fun upgradeThumbnailUrl(url: String): String {
            return url
                .replace(Regex("=w\\d+-h\\d+"), "=w544-h544")
                .replace(Regex("=s\\d+"), "=s544")
        }

        fun formatDurationSeconds(seconds: Long): String {
            if (seconds <= 0L) return ""
            val hrs = seconds / 3600
            val mins = (seconds % 3600) / 60
            val secs = seconds % 60
            return if (hrs > 0) {
                "%d:%02d:%02d".format(hrs, mins, secs)
            } else {
                "%d:%02d".format(mins, secs)
            }
        }

        fun formatDurationMillis(millis: Long): String {
            if (millis <= 0L) return "0:00"
            return formatDurationSeconds(millis / 1000L).ifEmpty { "0:00" }
        }
    }
}

@Serializable
data class DownloadedTrack(
    val track: Track,
    val filePath: String,
    val fileSizeBytes: Long,
    val downloadedAtMs: Long
)

@Serializable
data class LocalPlaylist(
    val id: String,
    val name: String,
    val tracks: List<Track> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class PlayStat(
    val track: Track,
    val playCount: Int = 1,
    val lastPlayedAtMs: Long = System.currentTimeMillis()
)

enum class SearchFilter(val label: String, val param: String?) {
    ALL("All", null),
    SONGS("Songs", "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"),
    VIDEOS("Videos", "EgWKAQIQAWoKEAkQBRAKEAMQBA%3D%3D"),
    ALBUMS("Albums", "EgWKAQIYAWoKEAkQBRAKEAMQBA%3D%3D")
}

data class SearchSuggestionsResult(
    val queries: List<String> = emptyList(),
    val recommendedTracks: List<Track> = emptyList()
)

data class ResolvedStream(
    val trackId: String,
    val streamUrl: String,
    val mimeType: String,
    val bitrateKbps: Int,
    val expiresAtMs: Long,
    val clientName: String = "unknown",
    val headers: Map<String, String> = emptyMap(),
    val contentLengthBytes: Long? = null,
    val useBoundedRange: Boolean = true
)
