package com.glassmusic.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.glassmusic.app.data.AlbumDetail
import com.glassmusic.app.data.ApiClient
import com.glassmusic.app.data.ArtistDetail
import com.glassmusic.app.data.AuthStatus
import com.glassmusic.app.data.ChartSection
import com.glassmusic.app.data.HomeShelf
import com.glassmusic.app.data.LibraryResponse
import com.glassmusic.app.data.LocalPlaylist
import com.glassmusic.app.data.LocalStore
import com.glassmusic.app.data.LocalStoreSnapshot
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.data.MoodCategory
import com.glassmusic.app.data.PlaylistDetail
import com.glassmusic.app.player.MusicPlayerController
import com.glassmusic.app.player.PlayerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DetailRoute {
  data class Album(val id: String) : DetailRoute
  data class Playlist(val id: String) : DetailRoute
  data class Artist(val id: String) : DetailRoute
  data class LocalPlaylistDetail(val id: String) : DetailRoute
}

data class DetailUiState(
  val loading: Boolean = false,
  val error: String? = null,
  val album: AlbumDetail? = null,
  val playlist: PlaylistDetail? = null,
  val artist: ArtistDetail? = null,
  val localPlaylist: LocalPlaylist? = null,
)

data class AppUiState(
  val backendUrl: String = LocalStore.DEFAULT_BASE_URL,
  val serverStatusText: String = "",
  val serverConnecting: Boolean = false,
  val authStatus: AuthStatus = AuthStatus(),
  val homeShelves: List<HomeShelf> = emptyList(),
  val chartSections: List<ChartSection> = emptyList(),
  val chartCountry: String = "ZZ",
  val homeLoading: Boolean = true,
  val homeError: String? = null,
  val browseLoading: Boolean = false,
  val moods: List<MoodCategory> = emptyList(),
  val selectedMoodParams: String? = null,
  val selectedMoodTitle: String = "",
  val moodPlaylists: List<MediaItem> = emptyList(),
  val moodLoading: Boolean = false,
  val searchQuery: String = "",
  val searchFilter: String? = null,
  val searchResults: List<MediaItem> = emptyList(),
  val searchLoading: Boolean = false,
  val searchError: String? = null,
  val ytmLibrary: LibraryResponse? = null,
  val ytmLibraryLoading: Boolean = false,
  val localStore: LocalStoreSnapshot = LocalStoreSnapshot(),
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {
  private val localStore = LocalStore(application)
  val api = ApiClient(localStore.loadBaseUrl())

  private val _ui = MutableStateFlow(
    AppUiState(
      backendUrl = localStore.loadBaseUrl(),
      localStore = localStore.loadSnapshot(),
    ),
  )
  val ui: StateFlow<AppUiState> = _ui.asStateFlow()

  private val _detail = MutableStateFlow(DetailUiState())
  val detail: StateFlow<DetailUiState> = _detail.asStateFlow()

  val playerController = MusicPlayerController(
    context = application,
    api = api,
    onTrackStarted = { track -> recordRecent(track) },
  )
  val playerState: StateFlow<PlayerUiState> = playerController.state

  init {
    refreshHomeAndAuth()
  }

  fun refreshHomeAndAuth() {
    viewModelScope.launch {
      _ui.update { it.copy(homeLoading = true, homeError = null) }
      runCatching { api.authStatus() }
        .onSuccess { status ->
          _ui.update { it.copy(authStatus = status) }
          if (status.authenticated) refreshLibrary()
        }

      val homeRes = runCatching { api.getHome(6) }.getOrNull()
      val chartsRes = runCatching { api.getCharts(_ui.value.chartCountry) }
      chartsRes
        .onSuccess { charts ->
          _ui.update {
            it.copy(
              homeShelves = homeRes?.shelves.orEmpty(),
              chartSections = charts.sections,
              homeLoading = false,
              homeError = null,
            )
          }
        }
        .onFailure { err ->
          _ui.update {
            it.copy(
              homeShelves = homeRes?.shelves.orEmpty(),
              homeLoading = false,
              homeError = if (homeRes?.shelves.isNullOrEmpty()) {
                "Cannot reach backend at ${api.baseUrl} (${err.message}). Open Settings to configure server URL."
              } else {
                null
              },
            )
          }
        }
    }
  }

  fun selectChartCountry(country: String) {
    _ui.update { it.copy(chartCountry = country, browseLoading = true) }
    viewModelScope.launch {
      runCatching { api.getCharts(country) }
        .onSuccess { charts ->
          _ui.update { it.copy(chartSections = charts.sections, browseLoading = false) }
        }
        .onFailure {
          _ui.update { it.copy(browseLoading = false) }
        }
    }
  }

  fun ensureMoodsLoaded() {
    if (_ui.value.moods.isNotEmpty()) return
    viewModelScope.launch {
      _ui.update { it.copy(moodLoading = true) }
      runCatching { api.getMoods() }
        .onSuccess { res ->
          val first = res.categories.firstOrNull()?.items?.firstOrNull()
          _ui.update { it.copy(moods = res.categories, moodLoading = false) }
          if (first != null) selectMood(first.params, first.title)
        }
        .onFailure {
          _ui.update { it.copy(moodLoading = false) }
        }
    }
  }

  fun selectMood(params: String, title: String) {
    _ui.update { it.copy(selectedMoodParams = params, selectedMoodTitle = title, moodLoading = true) }
    viewModelScope.launch {
      runCatching { api.getMoodPlaylists(params) }
        .onSuccess { res ->
          _ui.update { it.copy(moodPlaylists = res.playlists, moodLoading = false) }
        }
        .onFailure {
          _ui.update { it.copy(moodLoading = false) }
        }
    }
  }

  fun updateSearchQuery(query: String) {
    _ui.update { it.copy(searchQuery = query) }
  }

  fun setSearchFilter(filter: String?) {
    _ui.update { it.copy(searchFilter = filter) }
    if (_ui.value.searchQuery.isNotBlank()) {
      performSearch(_ui.value.searchQuery, filter)
    }
  }

  fun performSearch(query: String = _ui.value.searchQuery, filter: String? = _ui.value.searchFilter) {
    val clean = query.trim()
    if (clean.isBlank()) {
      _ui.update { it.copy(searchResults = emptyList(), searchError = null) }
      return
    }
    _ui.update { it.copy(searchQuery = clean, searchLoading = true, searchError = null) }
    viewModelScope.launch {
      runCatching { api.search(clean, filter, 30) }
        .onSuccess { res ->
          _ui.update { it.copy(searchResults = res.results, searchLoading = false) }
        }
        .onFailure { err ->
          _ui.update { it.copy(searchLoading = false, searchError = err.message) }
        }
    }
  }

  fun loadDetail(route: DetailRoute) {
    viewModelScope.launch {
      when (route) {
        is DetailRoute.LocalPlaylistDetail -> {
          val found = _ui.value.localStore.playlists.find { it.id == route.id }
          _detail.value = DetailUiState(localPlaylist = found)
        }
        is DetailRoute.Album -> {
          _detail.value = DetailUiState(loading = true)
          runCatching { api.getAlbum(route.id) }
            .onSuccess { _detail.value = DetailUiState(album = it) }
            .onFailure { _detail.value = DetailUiState(error = it.message) }
        }
        is DetailRoute.Playlist -> {
          _detail.value = DetailUiState(loading = true)
          runCatching { api.getPlaylist(route.id) }
            .onSuccess { _detail.value = DetailUiState(playlist = it) }
            .onFailure { _detail.value = DetailUiState(error = it.message) }
        }
        is DetailRoute.Artist -> {
          _detail.value = DetailUiState(loading = true)
          runCatching { api.getArtist(route.id) }
            .onSuccess { _detail.value = DetailUiState(artist = it) }
            .onFailure { _detail.value = DetailUiState(error = it.message) }
        }
      }
    }
  }

  fun isFavorite(videoId: String?): Boolean {
    if (videoId.isNullOrBlank()) return false
    val st = _ui.value
    if (st.authStatus.authenticated && st.ytmLibrary?.liked?.any { it.videoId == videoId } == true) {
      return true
    }
    return st.localStore.favorites.any { it.videoId == videoId }
  }

  fun toggleFavorite(track: MediaItem) {
    val videoId = track.videoId ?: return
    val currentlyFav = isFavorite(videoId)
    val snap = _ui.value.localStore
    val updatedFavs = if (snap.favorites.any { it.videoId == videoId }) {
      snap.favorites.filterNot { it.videoId == videoId }
    } else {
      listOf(track) + snap.favorites
    }
    val nextSnap = snap.copy(favorites = updatedFavs)
    localStore.saveSnapshot(nextSnap)
    _ui.update { it.copy(localStore = nextSnap) }

    if (_ui.value.authStatus.authenticated) {
      viewModelScope.launch {
        runCatching {
          api.rateSong(videoId, if (currentlyFav) "INDIFFERENT" else "LIKE")
          refreshLibrary()
        }
      }
    }
  }

  fun createPlaylist(title: String, description: String, cloud: Boolean) {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return
    if (cloud && _ui.value.authStatus.authenticated) {
      viewModelScope.launch {
        runCatching {
          api.createPlaylist(cleanTitle, description.trim())
          refreshLibrary()
        }
      }
      return
    }
    val snap = _ui.value.localStore
    val pl = LocalPlaylist(
      id = "local-${System.currentTimeMillis()}",
      title = cleanTitle,
      description = description.trim(),
    )
    val nextSnap = snap.copy(playlists = listOf(pl) + snap.playlists)
    localStore.saveSnapshot(nextSnap)
    _ui.update { it.copy(localStore = nextSnap) }
  }

  fun addTrackToLocalPlaylist(playlistId: String, track: MediaItem) {
    val videoId = track.videoId ?: return
    val snap = _ui.value.localStore
    val nextPlaylists = snap.playlists.map { pl ->
      if (pl.id != playlistId) pl
      else if (pl.tracks.any { it.videoId == videoId }) pl
      else pl.copy(tracks = pl.tracks + track)
    }
    val nextSnap = snap.copy(playlists = nextPlaylists)
    localStore.saveSnapshot(nextSnap)
    _ui.update { it.copy(localStore = nextSnap) }
  }

  fun addTrackToYtmPlaylist(playlistId: String, track: MediaItem) {
    val videoId = track.videoId ?: return
    viewModelScope.launch {
      runCatching {
        api.addPlaylistItems(playlistId, listOf(videoId))
        refreshLibrary()
      }
    }
  }

  fun refreshLibrary() {
    if (!_ui.value.authStatus.authenticated) return
    viewModelScope.launch {
      _ui.update { it.copy(ytmLibraryLoading = true) }
      runCatching { api.getLibrary() }
        .onSuccess { lib -> _ui.update { it.copy(ytmLibrary = lib, ytmLibraryLoading = false) } }
        .onFailure { _ui.update { it.copy(ytmLibraryLoading = false) } }
    }
  }

  fun saveBackendUrlAndTest(url: String) {
    val clean = url.trim().trimEnd('/')
    if (clean.isBlank()) return
    localStore.saveBaseUrl(clean)
    api.updateBaseUrl(clean)
    playerController.resetStreamFallback()
    _ui.update { it.copy(backendUrl = clean, serverConnecting = true, serverStatusText = "Testing...") }
    viewModelScope.launch {
      runCatching { api.health() }
        .onSuccess { health ->
          _ui.update {
            it.copy(
              serverConnecting = false,
              authStatus = health.auth,
              serverStatusText = "Connected (${health.status})",
            )
          }
          refreshHomeAndAuth()
        }
        .onFailure { err ->
          _ui.update {
            it.copy(
              serverConnecting = false,
              serverStatusText = "Failed: ${err.message}",
            )
          }
        }
    }
  }

  fun connectBrowserHeaders(headersRaw: String, onSuccess: () -> Unit) {
    _ui.update { it.copy(serverConnecting = true, serverStatusText = "Signing in...") }
    viewModelScope.launch {
      runCatching { api.authBrowser(headersRaw) }
        .onSuccess { status ->
          _ui.update {
            it.copy(
              serverConnecting = false,
              authStatus = status,
              serverStatusText = "Signed in as ${status.account?.accountName ?: "YouTube Music"}",
            )
          }
          refreshLibrary()
          onSuccess()
        }
        .onFailure { err ->
          _ui.update {
            it.copy(
              serverConnecting = false,
              serverStatusText = "Sign-in failed: ${err.message}",
            )
          }
        }
    }
  }

  fun signOut() {
    viewModelScope.launch {
      runCatching { api.signOut() }
        .onSuccess { status ->
          _ui.update { it.copy(authStatus = status, ytmLibrary = null, serverStatusText = "Signed out") }
        }
    }
  }

  private fun recordRecent(track: MediaItem) {
    val id = track.videoId ?: return
    val snap = _ui.value.localStore
    val updated = (listOf(track) + snap.recents.filterNot { it.videoId == id }).take(40)
    val nextSnap = snap.copy(recents = updated)
    localStore.saveSnapshot(nextSnap)
    _ui.update { it.copy(localStore = nextSnap) }
  }

  override fun onCleared() {
    playerController.release()
    super.onCleared()
  }
}
