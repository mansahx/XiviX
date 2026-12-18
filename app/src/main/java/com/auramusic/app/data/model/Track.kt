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
    ALBUMS("Albums", "EgWKAQIYAWoKEAkQBRAKEAMQBA%3D%3D"),
    ARTISTS("Artists", "EgWKAQIgAWoKEAkQBRAKEAMQBA%3D%3D"),
    PLAYLISTS("Playlists", "EgeKAQQoAEABagwQDhAKEAMQBRAJEAQ%3D")
}

enum class BrowseItemType {
    ARTIST,
    ALBUM,
    PLAYLIST
}

data class SearchBrowseItem(
    val browseId: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
    val type: BrowseItemType
) {
    val bestArtworkUrl: String
        get() = if (thumbnailUrl.isNotBlank()) Track.upgradeThumbnailUrl(thumbnailUrl) else ""
}

data class GroupedSearchResult(
    val topResult: Track? = null,
    val songs: List<Track> = emptyList(),
    val albums: List<SearchBrowseItem> = emptyList(),
    val artists: List<SearchBrowseItem> = emptyList(),
    val playlists: List<SearchBrowseItem> = emptyList(),
    val continuationToken: String? = null
) {
    val isEmpty: Boolean
        get() = topResult == null && songs.isEmpty() && albums.isEmpty() && artists.isEmpty() && playlists.isEmpty()

    fun mergeWith(next: GroupedSearchResult): GroupedSearchResult {
        val topId = topResult?.id
        return copy(
            songs = (songs + next.songs).distinctBy { it.id }.filter { it.id != topId },
            albums = (albums + next.albums).distinctBy { it.browseId },
            artists = (artists + next.artists).distinctBy { it.browseId },
            playlists = (playlists + next.playlists).distinctBy { it.browseId },
            continuationToken = next.continuationToken
        )
    }
}

data class BrowseDetailResult(
    val item: SearchBrowseItem,
    val tracks: List<Track> = emptyList(),
    val subtitle: String = item.subtitle
)

data class SearchSuggestionsResult(
    val queries: List<String> = emptyList(),
    val recommendedTracks: List<Track> = emptyList()
)

data class PlaybackProgress(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

enum class PlaybackErrorCode {
    STREAM_BLOCKED_403,
    STREAM_RESOLVE_FAILED,
    GENERIC
}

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
