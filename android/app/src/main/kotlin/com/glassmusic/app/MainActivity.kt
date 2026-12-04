package com.glassmusic.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.ui.DetailRoute
import com.glassmusic.app.ui.MusicViewModel
import com.glassmusic.app.ui.components.AmbientGlassBackdrop
import com.glassmusic.app.ui.components.FloatingBottomNavBar
import com.glassmusic.app.ui.components.FloatingMiniPlayer
import com.glassmusic.app.ui.components.NavTabItem
import com.glassmusic.app.ui.screens.AddToPlaylistDialog
import com.glassmusic.app.ui.screens.BrowseChartsScreen
import com.glassmusic.app.ui.screens.CreatePlaylistDialog
import com.glassmusic.app.ui.screens.DetailScreen
import com.glassmusic.app.ui.screens.LibraryScreen
import com.glassmusic.app.ui.screens.ListenNowScreen
import com.glassmusic.app.ui.screens.NowPlayingSheet
import com.glassmusic.app.ui.screens.RadioMoodsScreen
import com.glassmusic.app.ui.screens.SearchScreen
import com.glassmusic.app.ui.screens.SettingsSheet
import com.glassmusic.app.ui.theme.GlassMusicTheme
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      GlassMusicTheme {
        GlassMusicApp()
      }
    }
  }
}

private val APP_TABS = listOf(
  NavTabItem("home", "Home", Icons.Rounded.Home),
  NavTabItem("browse", "Browse", Icons.Rounded.Explore),
  NavTabItem("radio", "Radio", Icons.Rounded.Radio),
  NavTabItem("search", "Search", Icons.Rounded.Search),
  NavTabItem("library", "Library", Icons.Rounded.LibraryMusic),
)

@Composable
fun GlassMusicApp(vm: MusicViewModel = viewModel()) {
  val ui by vm.ui.collectAsState()
  val player by vm.playerState.collectAsState()
  val detail by vm.detail.collectAsState()

  var activeTab by remember { mutableStateOf("home") }
  var detailStack by remember { mutableStateOf<List<DetailRoute>>(emptyList()) }
  var playerSheetOpen by remember { mutableStateOf(false) }
  var settingsOpen by remember { mutableStateOf(false) }
  var createPlaylistOpen by remember { mutableStateOf(false) }
  var addToPlaylistTrack by remember { mutableStateOf<MediaItem?>(null) }

  val hazeState = rememberHazeState()

  val openDetail: (DetailRoute) -> Unit = { route ->
    detailStack = detailStack + route
    vm.loadDetail(route)
  }

  val openMediaItem: (MediaItem) -> Unit = { item ->
    val bId = item.browseId
    when {
      item.resultType == "artist" && !bId.isNullOrBlank() -> openDetail(DetailRoute.Artist(bId))
      item.resultType == "album" && !bId.isNullOrBlank() -> openDetail(DetailRoute.Album(bId))
      !item.playlistId.isNullOrBlank() -> openDetail(DetailRoute.Playlist(item.playlistId))
      !bId.isNullOrBlank() && bId.startsWith("UC") -> openDetail(DetailRoute.Artist(bId))
      !bId.isNullOrBlank() && bId.startsWith("MPRE") -> openDetail(DetailRoute.Album(bId))
      !bId.isNullOrBlank() -> openDetail(DetailRoute.Playlist(bId.removePrefix("VL")))
    }
  }

  BackHandler(enabled = detailStack.isNotEmpty() && !playerSheetOpen) {
    val updated = detailStack.dropLast(1)
    detailStack = updated
    updated.lastOrNull()?.let { vm.loadDetail(it) }
  }

  val bottomChromePadding = if (player.currentTrack != null) 172.dp else 102.dp

  Box(modifier = Modifier.fillMaxSize()) {
    AmbientGlassBackdrop(palette = player.palette)

    // Main Scrollable Content Layer (captured as HazeSource for floating liquid glass bars)
    Box(
      modifier = Modifier
        .fillMaxSize()
        .hazeSource(hazeState)
        .let { if (detailStack.isEmpty()) it.statusBarsPadding() else it },
    ) {
      val activeDetail = detailStack.lastOrNull()
      if (activeDetail != null) {
        DetailScreen(
          route = activeDetail,
          detail = detail,
          player = player,
          isFavoriteFn = vm::isFavorite,
          onBack = {
            val updated = detailStack.dropLast(1)
            detailStack = updated
            updated.lastOrNull()?.let { vm.loadDetail(it) }
          },
          onPlayTrack = { t, q, label -> vm.playerController.playTrack(t, q, label) },
          onOpenItem = openMediaItem,
          onOpenAlbum = { id -> openDetail(DetailRoute.Album(id)) },
          onOpenArtist = { id -> openDetail(DetailRoute.Artist(id)) },
          onToggleFavorite = vm::toggleFavorite,
          onAddToQueue = { vm.playerController.addToQueue(it) },
          onAddToPlaylist = { addToPlaylistTrack = it },
          onStartRadio = { vm.playerController.startRadio(it) },
          bottomPadding = bottomChromePadding,
        )
      } else {
        when (activeTab) {
          "home" -> ListenNowScreen(
            ui = ui,
            player = player,
            isFavoriteFn = vm::isFavorite,
            onPlayTrack = { t, q, label -> vm.playerController.playTrack(t, q, label) },
            onOpenItem = openMediaItem,
            onOpenAlbum = { id -> openDetail(DetailRoute.Album(id)) },
            onOpenArtist = { id -> openDetail(DetailRoute.Artist(id)) },
            onToggleFavorite = vm::toggleFavorite,
            onAddToQueue = { vm.playerController.addToQueue(it) },
            onAddToPlaylist = { addToPlaylistTrack = it },
            onStartRadio = { vm.playerController.startRadio(it) },
            onSeeAllCharts = { activeTab = "browse" },
            onOpenSettings = { settingsOpen = true },
            onRetry = { vm.refreshHomeAndAuth() },
            bottomPadding = bottomChromePadding,
          )
          "browse" -> BrowseChartsScreen(
            ui = ui,
            player = player,
            isFavoriteFn = vm::isFavorite,
            onSelectCountry = vm::selectChartCountry,
            onPlayTrack = { t, q, label -> vm.playerController.playTrack(t, q, label) },
            onOpenItem = openMediaItem,
            onOpenAlbum = { id -> openDetail(DetailRoute.Album(id)) },
            onOpenArtist = { id -> openDetail(DetailRoute.Artist(id)) },
            onToggleFavorite = vm::toggleFavorite,
            onAddToQueue = { vm.playerController.addToQueue(it) },
            onAddToPlaylist = { addToPlaylistTrack = it },
            onStartRadio = { vm.playerController.startRadio(it) },
            bottomPadding = bottomChromePadding,
          )
          "radio" -> RadioMoodsScreen(
            ui = ui,
            onSelectMood = vm::selectMood,
            onOpenItem = openMediaItem,
            bottomPadding = bottomChromePadding,
          )
          "search" -> SearchScreen(
            ui = ui,
            player = player,
            isFavoriteFn = vm::isFavorite,
            onQueryChange = vm::updateSearchQuery,
            onSearchSubmit = { q -> vm.performSearch(q) },
            onSelectFilter = vm::setSearchFilter,
            onPlayTrack = { t, q, label -> vm.playerController.playTrack(t, q, label) },
            onOpenItem = openMediaItem,
            onOpenAlbum = { id -> openDetail(DetailRoute.Album(id)) },
            onOpenArtist = { id -> openDetail(DetailRoute.Artist(id)) },
            onToggleFavorite = vm::toggleFavorite,
            onAddToQueue = { vm.playerController.addToQueue(it) },
            onAddToPlaylist = { addToPlaylistTrack = it },
            onStartRadio = { vm.playerController.startRadio(it) },
            bottomPadding = bottomChromePadding,
          )
          "library" -> LibraryScreen(
            ui = ui,
            player = player,
            isFavoriteFn = vm::isFavorite,
            onPlayTrack = { t, q, label -> vm.playerController.playTrack(t, q, label) },
            onOpenItem = openMediaItem,
            onOpenLocalPlaylist = { id -> openDetail(DetailRoute.LocalPlaylistDetail(id)) },
            onOpenAlbum = { id -> openDetail(DetailRoute.Album(id)) },
            onOpenArtist = { id -> openDetail(DetailRoute.Artist(id)) },
            onToggleFavorite = vm::toggleFavorite,
            onAddToQueue = { vm.playerController.addToQueue(it) },
            onAddToPlaylist = { addToPlaylistTrack = it },
            onStartRadio = { vm.playerController.startRadio(it) },
            onCreatePlaylist = { createPlaylistOpen = true },
            onOpenSettings = { settingsOpen = true },
            bottomPadding = bottomChromePadding,
          )
        }
      }
    }

    // Floating Dual Haze Chrome: Mini-Player Pill + 5-Tab Bottom Navigation Pill
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
      val currentTrack = player.currentTrack
      if (currentTrack != null) {
        val frac = if (player.durationMs > 0L) {
          player.positionMs.toFloat() / player.durationMs.toFloat()
        } else {
          0f
        }
        FloatingMiniPlayer(
          hazeState = hazeState,
          track = currentTrack,
          isPlaying = player.isPlaying,
          isBuffering = player.isBuffering,
          progress = frac,
          onTap = { playerSheetOpen = true },
          onTogglePlay = { vm.playerController.togglePlayPause() },
          onNext = { vm.playerController.next() },
        )
        Spacer(Modifier.height(10.dp))
      }

      FloatingBottomNavBar(
        hazeState = hazeState,
        tabs = APP_TABS,
        selectedTab = activeTab,
        onSelectTab = { next ->
          detailStack = emptyList()
          activeTab = next
          if (next == "radio") vm.ensureMoodsLoaded()
        },
      )
    }

    // Expanded BitChord + Apple Music Now Playing & Synced Lyrics Modal
    AnimatedVisibility(
      visible = playerSheetOpen && player.currentTrack != null,
      enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
      exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
    ) {
      NowPlayingSheet(
        player = player,
        isFavorite = vm.isFavorite(player.currentTrack?.videoId),
        onDismiss = { playerSheetOpen = false },
        onTogglePlayPause = { vm.playerController.togglePlayPause() },
        onNext = { vm.playerController.next() },
        onPrevious = { vm.playerController.previous() },
        onSeekTo = { vm.playerController.seekTo(it) },
        onToggleShuffle = { vm.playerController.toggleShuffle() },
        onCycleRepeat = { vm.playerController.cycleRepeat() },
        onToggleFavorite = vm::toggleFavorite,
        onStartRadio = { vm.playerController.startRadio(it) },
        onSelectQueueIndex = { vm.playerController.playQueueIndex(it) },
      )
    }
  }

  if (settingsOpen) {
    SettingsSheet(
      ui = ui,
      onDismiss = { settingsOpen = false },
      onSaveAndTestUrl = vm::saveBackendUrlAndTest,
      onConnectHeaders = { headers -> vm.connectBrowserHeaders(headers) { settingsOpen = false } },
      onSignOut = vm::signOut,
    )
  }

  if (createPlaylistOpen) {
    CreatePlaylistDialog(
      authenticated = ui.authStatus.authenticated,
      onDismiss = { createPlaylistOpen = false },
      onCreate = vm::createPlaylist,
    )
  }

  addToPlaylistTrack?.let { target ->
    AddToPlaylistDialog(
      track = target,
      localPlaylists = ui.localStore.playlists,
      ytmPlaylists = ui.ytmLibrary?.playlists.orEmpty(),
      onDismiss = { addToPlaylistTrack = null },
      onSelectLocal = vm::addTrackToLocalPlaylist,
      onSelectYtm = vm::addTrackToYtmPlaylist,
      onCreateNew = { createPlaylistOpen = true },
    )
  }
}

@Preview(showBackground = true, backgroundColor = 0xFF09090E)
@Composable
private fun FloatingChromePreview() {
  GlassMusicTheme {
    val hazeState = rememberHazeState()
    Box(modifier = Modifier.fillMaxSize()) {
      AmbientGlassBackdrop(palette = com.glassmusic.app.player.AdaptivePalette())
      Column(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(14.dp),
      ) {
        FloatingMiniPlayer(
          hazeState = hazeState,
          track = MediaItem(title = "Blinding Lights", subtitle = "The Weeknd", videoId = "demo"),
          isPlaying = true,
          isBuffering = false,
          progress = 0.4f,
          onTap = {},
          onTogglePlay = {},
          onNext = {},
        )
        Spacer(Modifier.height(10.dp))
        FloatingBottomNavBar(
          hazeState = hazeState,
          tabs = APP_TABS,
          selectedTab = "home",
          onSelectTab = {},
        )
      }
    }
  }
}
