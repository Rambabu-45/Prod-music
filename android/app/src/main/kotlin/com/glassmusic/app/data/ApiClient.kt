package com.glassmusic.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
private data class ErrorDetail(val detail: String? = null)

@Serializable
private data class BrowserAuthBody(val headers_raw: String)

@Serializable
private data class RateBody(val videoId: String, val rating: String)

@Serializable
private data class CreatePlaylistBody(
  val title: String,
  val description: String = "",
  val privacy: String = "PRIVATE",
)

@Serializable
private data class AddPlaylistItemsBody(val videoIds: List<String>)

class ApiClient(initialBaseUrl: String) {
  @Volatile
  var baseUrl: String = initialBaseUrl.trimEnd('/')
    private set

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
  }

  private val client = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(35, TimeUnit.SECONDS)
    .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  fun updateBaseUrl(url: String) {
    baseUrl = url.trim().trimEnd('/')
  }

  fun streamUrl(videoId: String): String = "$baseUrl/api/stream/${enc(videoId)}"

  suspend fun health(): HealthResponse = get("/api/health")

  suspend fun authStatus(): AuthStatus = get("/api/auth/status")

  suspend fun authBrowser(headersRaw: String): AuthStatus =
    post("/api/auth/browser", json.encodeToString(BrowserAuthBody.serializer(), BrowserAuthBody(headersRaw)))

  suspend fun signOut(): AuthStatus = post("/api/auth/signout", "{}")

  suspend fun getHome(limit: Int = 8): HomeResponse = get("/api/home?limit=$limit")

  suspend fun getCharts(country: String = "ZZ"): ChartsResponse =
    get("/api/charts?country=${enc(country)}")

  suspend fun getMoods(): MoodsResponse = get("/api/moods")

  suspend fun getMoodPlaylists(params: String): MoodPlaylistsResponse =
    get("/api/moods/playlists?params=${enc(params)}")

  suspend fun search(query: String, filter: String? = null, limit: Int = 25): SearchResponse {
    val filterPart = filter?.let { "&filter=${enc(it)}" } ?: ""
    return get("/api/search?q=${enc(query)}$filterPart&limit=$limit")
  }

  suspend fun getAlbum(browseId: String): AlbumDetail =
    get("/api/album/${enc(browseId)}")

  suspend fun getPlaylist(playlistId: String): PlaylistDetail =
    get("/api/playlist/${enc(playlistId)}")

  suspend fun getArtist(channelId: String): ArtistDetail =
    get("/api/artist/${enc(channelId)}")

  suspend fun getWatch(videoId: String, radio: Boolean = true, limit: Int = 25): WatchResponse =
    get("/api/watch?video_id=${enc(videoId)}&radio=$radio&limit=$limit")

  suspend fun getLyrics(
    videoId: String,
    title: String? = null,
    artist: String? = null,
    durationSeconds: Int? = null,
  ): LyricsResponse {
    val qs = buildList {
      if (!title.isNullOrBlank()) add("title=${enc(title)}")
      if (!artist.isNullOrBlank()) add("artist=${enc(artist)}")
      if (durationSeconds != null && durationSeconds > 0) add("duration=$durationSeconds")
    }
    val suffix = if (qs.isEmpty()) "" else "?${qs.joinToString("&")}"
    return get("/api/lyrics/${enc(videoId)}$suffix")
  }

  suspend fun getLibrary(): LibraryResponse = get("/api/library")

  suspend fun rateSong(videoId: String, rating: String) {
    postUnit("/api/library/rate", json.encodeToString(RateBody.serializer(), RateBody(videoId, rating)))
  }

  suspend fun createPlaylist(title: String, description: String = "") {
    postUnit(
      "/api/library/playlists",
      json.encodeToString(CreatePlaylistBody.serializer(), CreatePlaylistBody(title, description)),
    )
  }

  suspend fun addPlaylistItems(playlistId: String, videoIds: List<String>) {
    postUnit(
      "/api/library/playlists/${enc(playlistId)}/items",
      json.encodeToString(AddPlaylistItemsBody.serializer(), AddPlaylistItemsBody(videoIds)),
    )
  }

  private suspend inline fun <reified T> get(path: String): T = withContext(Dispatchers.IO) {
    val req = Request.Builder().url("$baseUrl$path").get().build()
    execute(req)
  }

  private suspend inline fun <reified T> post(path: String, bodyJson: String): T =
    withContext(Dispatchers.IO) {
      val req = Request.Builder()
        .url("$baseUrl$path")
        .post(bodyJson.toRequestBody(jsonMediaType))
        .build()
      execute(req)
    }

  private suspend fun postUnit(path: String, bodyJson: String) = withContext(Dispatchers.IO) {
    val req = Request.Builder()
      .url("$baseUrl$path")
      .post(bodyJson.toRequestBody(jsonMediaType))
      .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) {
        val text = resp.body.string()
        val detail = runCatching { json.decodeFromString(ErrorDetail.serializer(), text).detail }.getOrNull()
        throw IllegalStateException(detail ?: "HTTP ${resp.code}")
      }
    }
  }

  private inline fun <reified T> execute(req: Request): T {
    client.newCall(req).execute().use { resp ->
      val text = resp.body.string()
      if (!resp.isSuccessful) {
        val detail = runCatching { json.decodeFromString(ErrorDetail.serializer(), text).detail }.getOrNull()
        throw IllegalStateException(detail ?: "Request failed (${resp.code})")
      }
      return json.decodeFromString(text)
    }
  }

  private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
