package com.glassmusic.app.data

import kotlinx.serialization.Serializable

@Serializable
data class ArtistRef(
  val name: String = "",
  val id: String? = null,
)

@Serializable
data class AlbumRef(
  val name: String = "",
  val id: String? = null,
)

@Serializable
data class MediaItem(
  val resultType: String = "song",
  val videoId: String? = null,
  val setVideoId: String? = null,
  val browseId: String? = null,
  val playlistId: String? = null,
  val title: String = "Untitled",
  val subtitle: String? = null,
  val artists: List<ArtistRef> = emptyList(),
  val album: AlbumRef? = null,
  val duration: String? = null,
  val durationSeconds: Int? = null,
  val views: String? = null,
  val subscribers: String? = null,
  val rank: String? = null,
  val year: String? = null,
  val isExplicit: Boolean = false,
  val likeStatus: String? = null,
  val thumbnail: String? = null,
  val category: String? = null,
  val params: String? = null,
) {
  fun displaySubtitle(): String {
    if (resultType == "artist") {
      return listOfNotNull(
        rank?.let { "#$it" },
        subscribers?.let { "$it subscribers" },
      ).joinToString(" · ").ifBlank { "Artist" }
    }
    if (artists.isNotEmpty()) {
      return artists.joinToString(", ") { it.name }
    }
    return subtitle ?: year ?: resultType.replaceFirstChar { it.uppercase() }
  }
}

@Serializable
data class HomeShelf(
  val title: String = "Featured",
  val contents: List<MediaItem> = emptyList(),
)

@Serializable
data class HomeResponse(
  val shelves: List<HomeShelf> = emptyList(),
)

@Serializable
data class ChartSection(
  val key: String = "",
  val title: String = "",
  val playlist: String? = null,
  val items: List<MediaItem> = emptyList(),
)

@Serializable
data class ChartsResponse(
  val country: String = "ZZ",
  val sections: List<ChartSection> = emptyList(),
)

@Serializable
data class MoodItem(
  val title: String = "",
  val params: String = "",
)

@Serializable
data class MoodCategory(
  val title: String = "",
  val items: List<MoodItem> = emptyList(),
)

@Serializable
data class MoodsResponse(
  val categories: List<MoodCategory> = emptyList(),
)

@Serializable
data class MoodPlaylistsResponse(
  val playlists: List<MediaItem> = emptyList(),
)

@Serializable
data class SearchResponse(
  val query: String = "",
  val filter: String? = null,
  val results: List<MediaItem> = emptyList(),
  val suggestions: List<String> = emptyList(),
)

@Serializable
data class AlbumDetail(
  val browseId: String = "",
  val title: String? = null,
  val type: String? = null,
  val description: String? = null,
  val year: String? = null,
  val trackCount: Int = 0,
  val duration: String? = null,
  val audioPlaylistId: String? = null,
  val artists: List<ArtistRef> = emptyList(),
  val thumbnail: String? = null,
  val tracks: List<MediaItem> = emptyList(),
)

@Serializable
data class PlaylistAuthor(
  val name: String? = null,
  val id: String? = null,
)

@Serializable
data class PlaylistDetail(
  val id: String = "",
  val title: String? = null,
  val description: String? = null,
  val author: PlaylistAuthor? = null,
  val year: String? = null,
  val trackCount: Int = 0,
  val duration: String? = null,
  val thumbnail: String? = null,
  val tracks: List<MediaItem> = emptyList(),
)

@Serializable
data class ArtistDetail(
  val channelId: String = "",
  val name: String? = null,
  val description: String? = null,
  val views: String? = null,
  val subscribers: String? = null,
  val thumbnail: String? = null,
  val songs: List<MediaItem> = emptyList(),
  val albums: List<MediaItem> = emptyList(),
  val singles: List<MediaItem> = emptyList(),
  val videos: List<MediaItem> = emptyList(),
  val related: List<MediaItem> = emptyList(),
)

@Serializable
data class WatchResponse(
  val playlistId: String? = null,
  val lyricsId: String? = null,
  val tracks: List<MediaItem> = emptyList(),
)

@Serializable
data class LyricLine(
  val text: String = "",
  val startTimeMs: Long? = null,
  val endTimeMs: Long? = null,
)

@Serializable
data class LyricsResponse(
  val available: Boolean = false,
  val hasTimestamps: Boolean = false,
  val lines: List<LyricLine> = emptyList(),
  val text: String? = null,
  val source: String? = null,
)

@Serializable
data class AccountInfo(
  val accountName: String? = null,
  val channelHandle: String? = null,
  val accountPhotoUrl: String? = null,
)

@Serializable
data class AuthStatus(
  val authenticated: Boolean = false,
  val mode: String = "guest",
  val account: AccountInfo? = null,
)

@Serializable
data class HealthResponse(
  val status: String = "",
  val auth: AuthStatus = AuthStatus(),
)

@Serializable
data class LibraryResponse(
  val playlists: List<MediaItem> = emptyList(),
  val songs: List<MediaItem> = emptyList(),
  val albums: List<MediaItem> = emptyList(),
  val artists: List<MediaItem> = emptyList(),
  val liked: List<MediaItem> = emptyList(),
  val history: List<MediaItem> = emptyList(),
)

@Serializable
data class LocalPlaylist(
  val id: String,
  val title: String,
  val description: String = "",
  val tracks: List<MediaItem> = emptyList(),
)

@Serializable
data class LocalStoreSnapshot(
  val favorites: List<MediaItem> = emptyList(),
  val recents: List<MediaItem> = emptyList(),
  val playlists: List<LocalPlaylist> = emptyList(),
)
