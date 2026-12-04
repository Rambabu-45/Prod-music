package com.glassmusic.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.player.PlayerUiState
import com.glassmusic.app.ui.AppUiState
import com.glassmusic.app.ui.components.GlassFilterPill
import com.glassmusic.app.ui.components.LiquidGlassCard
import com.glassmusic.app.ui.components.MediaArtworkCard
import com.glassmusic.app.ui.components.SpecularBorderBrush
import com.glassmusic.app.ui.components.TrackGlassRow
import com.glassmusic.app.ui.theme.AppleCrimson
import com.glassmusic.app.ui.theme.GlassFillElevated
import com.glassmusic.app.ui.theme.TextPrimary
import com.glassmusic.app.ui.theme.TextSecondary

@Composable
fun LibraryScreen(
  ui: AppUiState,
  player: PlayerUiState,
  isFavoriteFn: (String?) -> Boolean,
  onPlayTrack: (MediaItem, List<MediaItem>, String) -> Unit,
  onOpenItem: (MediaItem) -> Unit,
  onOpenLocalPlaylist: (String) -> Unit,
  onOpenAlbum: (String) -> Unit,
  onOpenArtist: (String) -> Unit,
  onToggleFavorite: (MediaItem) -> Unit,
  onAddToQueue: (MediaItem) -> Unit,
  onAddToPlaylist: (MediaItem) -> Unit,
  onStartRadio: (MediaItem) -> Unit,
  onCreatePlaylist: () -> Unit,
  onOpenSettings: () -> Unit,
  bottomPadding: Dp,
) {
  var sectionTab by remember { mutableStateOf("all") }
  val ytmLiked = ui.ytmLibrary?.liked.orEmpty()
  val favorites = if (ui.authStatus.authenticated && ytmLiked.isNotEmpty()) {
    ytmLiked
  } else {
    ui.localStore.favorites
  }
  val recents = ui.localStore.recents.ifEmpty { ui.ytmLibrary?.history.orEmpty() }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 18.dp, bottom = bottomPadding, start = 16.dp, end = 16.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Library", style = MaterialTheme.typography.displayLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(AppleCrimson)
              .clickable(onClick = onCreatePlaylist)
              .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(4.dp))
            Text("Playlist", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(GlassFillElevated)
              .border(1.dp, SpecularBorderBrush, CircleShape)
              .clickable(onClick = onOpenSettings),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = TextPrimary, modifier = Modifier.size(19.dp))
          }
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val tabs = listOf("all" to "Overview", "favorites" to "Favorites", "recents" to "Recents", "playlists" to "Playlists")
        items(tabs) { (id, label) ->
          GlassFilterPill(label = label, selected = sectionTab == id, onClick = { sectionTab = id })
        }
      }
    }

    if (ui.ytmLibraryLoading) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          CircularProgressIndicator(color = AppleCrimson, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
          Text("Syncing YouTube Music library...", color = TextSecondary, fontSize = 13.sp)
        }
      }
    }

    if (!ui.authStatus.authenticated && sectionTab == "all") {
      item {
        LiquidGlassCard(
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSettings),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Connect YouTube Music", style = MaterialTheme.typography.titleMedium)
            Text(
              "Local Favorites and Playlists are active. Sign in via Server Settings to sync your cloud Liked Songs, Albums & Playlists.",
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }
    }

    // Playlists
    if (sectionTab == "all" || sectionTab == "playlists") {
      val localPls = ui.localStore.playlists
      val cloudPls = ui.ytmLibrary?.playlists.orEmpty()
      if (localPls.isNotEmpty() || cloudPls.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Playlists", style = MaterialTheme.typography.headlineMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              items(localPls) { pl ->
                MediaArtworkCard(
                  item = MediaItem(
                    resultType = "playlist",
                    title = pl.title,
                    subtitle = "${pl.tracks.size} songs · Local",
                    thumbnail = pl.tracks.firstOrNull()?.thumbnail,
                  ),
                  onClick = { onOpenLocalPlaylist(pl.id) },
                )
              }
              items(cloudPls) { pl ->
                MediaArtworkCard(item = pl, onClick = { onOpenItem(pl) })
              }
            }
          }
        }
      }
    }

    // Favorites
    if (sectionTab == "all" || sectionTab == "favorites") {
      item {
        Text("Favorites (${favorites.size})", style = MaterialTheme.typography.headlineMedium)
      }
      if (favorites.isEmpty()) {
        item {
          LiquidGlassCard(shape = RoundedCornerShape(18.dp)) {
            Text(
              "Tap the heart icon on any song to save it to Favorites.",
              color = TextSecondary,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(favorites.take(if (sectionTab == "all") 10 else 50)) { track ->
          TrackGlassRow(
            track = track,
            isCurrent = player.currentTrack?.videoId == track.videoId,
            isPlaying = player.isPlaying,
            isFavorite = isFavoriteFn(track.videoId),
            onPlay = { onPlayTrack(track, favorites, "Favorites") },
            onToggleFavorite = { onToggleFavorite(track) },
            onAddToQueue = { onAddToQueue(track) },
            onAddToPlaylist = { onAddToPlaylist(track) },
            onStartRadio = { onStartRadio(track) },
            onOpenAlbum = track.album?.id?.let { id -> { onOpenAlbum(id) } },
            onOpenArtist = track.artists.firstOrNull()?.id?.let { id -> { onOpenArtist(id) } },
          )
        }
      }
    }

    // Recents
    if (sectionTab == "all" || sectionTab == "recents") {
      item {
        Text("Recently Played", style = MaterialTheme.typography.headlineMedium)
      }
      if (recents.isEmpty()) {
        item {
          LiquidGlassCard(shape = RoundedCornerShape(18.dp)) {
            Text(
              "Songs you play will appear here.",
              color = TextSecondary,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(recents.take(if (sectionTab == "all") 10 else 40)) { track ->
          TrackGlassRow(
            track = track,
            isCurrent = player.currentTrack?.videoId == track.videoId,
            isPlaying = player.isPlaying,
            isFavorite = isFavoriteFn(track.videoId),
            onPlay = { onPlayTrack(track, recents, "Recently Played") },
            onToggleFavorite = { onToggleFavorite(track) },
            onAddToQueue = { onAddToQueue(track) },
            onAddToPlaylist = { onAddToPlaylist(track) },
            onStartRadio = { onStartRadio(track) },
            onOpenAlbum = track.album?.id?.let { id -> { onOpenAlbum(id) } },
            onOpenArtist = track.artists.firstOrNull()?.id?.let { id -> { onOpenArtist(id) } },
          )
        }
      }
    }
  }
}
