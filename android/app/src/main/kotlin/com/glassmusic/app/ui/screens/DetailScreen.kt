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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.player.PlayerUiState
import com.glassmusic.app.ui.DetailRoute
import com.glassmusic.app.ui.DetailUiState
import com.glassmusic.app.ui.components.CoverArtwork
import com.glassmusic.app.ui.components.LiquidGlassCard
import com.glassmusic.app.ui.components.MediaArtworkCard
import com.glassmusic.app.ui.components.SpecularBorderBrush
import com.glassmusic.app.ui.components.TrackGlassRow
import com.glassmusic.app.ui.theme.AppleCrimson
import com.glassmusic.app.ui.theme.AppleObsidian
import com.glassmusic.app.ui.theme.GlassFillElevated
import com.glassmusic.app.ui.theme.TextPrimary
import com.glassmusic.app.ui.theme.TextSecondary

@Composable
fun DetailScreen(
  route: DetailRoute,
  detail: DetailUiState,
  player: PlayerUiState,
  isFavoriteFn: (String?) -> Boolean,
  onBack: () -> Unit,
  onPlayTrack: (MediaItem, List<MediaItem>, String) -> Unit,
  onOpenItem: (MediaItem) -> Unit,
  onOpenAlbum: (String) -> Unit,
  onOpenArtist: (String) -> Unit,
  onToggleFavorite: (MediaItem) -> Unit,
  onAddToQueue: (MediaItem) -> Unit,
  onAddToPlaylist: (MediaItem) -> Unit,
  onStartRadio: (MediaItem) -> Unit,
  bottomPadding: Dp,
) {
  if (detail.loading) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator(color = AppleCrimson)
    }
    return
  }

  if (detail.error != null) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
      }
      LiquidGlassCard(shape = RoundedCornerShape(18.dp)) {
        Text(detail.error, color = Color(0xFFFCA5A5), modifier = Modifier.padding(16.dp))
      }
    }
    return
  }

  val isArtist = route is DetailRoute.Artist
  val title = when (route) {
    is DetailRoute.Album -> detail.album?.title ?: "Album"
    is DetailRoute.Playlist -> detail.playlist?.title ?: "Playlist"
    is DetailRoute.Artist -> detail.artist?.name ?: "Artist"
    is DetailRoute.LocalPlaylistDetail -> detail.localPlaylist?.title ?: "Playlist"
  }
  val subtitle = when (route) {
    is DetailRoute.Album -> listOfNotNull(
      detail.album?.artists?.joinToString(", ") { it.name }?.takeIf { it.isNotBlank() },
      detail.album?.year,
      detail.album?.trackCount?.let { "$it tracks" },
    ).joinToString(" · ")
    is DetailRoute.Playlist -> listOfNotNull(
      detail.playlist?.author?.name,
      detail.playlist?.trackCount?.let { "$it tracks" },
      detail.playlist?.duration,
    ).joinToString(" · ")
    is DetailRoute.Artist -> listOfNotNull(
      detail.artist?.subscribers?.let { "$it subscribers" },
      detail.artist?.views,
    ).joinToString(" · ")
    is DetailRoute.LocalPlaylistDetail -> "Local Playlist · ${detail.localPlaylist?.tracks?.size ?: 0} tracks"
  }
  val heroImage = when (route) {
    is DetailRoute.Album -> detail.album?.thumbnail
    is DetailRoute.Playlist -> detail.playlist?.thumbnail
    is DetailRoute.Artist -> detail.artist?.thumbnail
    is DetailRoute.LocalPlaylistDetail -> detail.localPlaylist?.tracks?.firstOrNull()?.thumbnail
  }
  val tracks = when (route) {
    is DetailRoute.Album -> detail.album?.tracks.orEmpty()
    is DetailRoute.Playlist -> detail.playlist?.tracks.orEmpty()
    is DetailRoute.Artist -> detail.artist?.songs.orEmpty()
    is DetailRoute.LocalPlaylistDetail -> detail.localPlaylist?.tracks.orEmpty()
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = bottomPadding),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // BitChord-inspired Edge-to-Edge Immersive Header (see Banner right screen)
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(380.dp),
      ) {
        CoverArtwork(
          url = heroImage,
          contentDescription = title,
          shape = RoundedCornerShape(0.dp),
          modifier = Modifier.fillMaxSize(),
        )

        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color.Black.copy(alpha = 0.25f),
                  Color.Black.copy(alpha = 0.35f),
                  AppleObsidian.copy(alpha = 0.92f),
                  AppleObsidian,
                ),
              ),
            ),
        )

        // Top Floating Frosted Back Button
        Box(
          modifier = Modifier
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .border(1.dp, SpecularBorderBrush, CircleShape)
            .clickable(onClick = onBack),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        }

        // Centered Editorial Title + Play/Shuffle/Radio Pills
        Column(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.displayLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (subtitle.isNotBlank()) {
            Text(
              text = subtitle,
              color = TextSecondary,
              fontSize = 13.5.sp,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Spacer(Modifier.height(4.dp))

          // BitChord-style Centered White Circular Play flanked by Frosted Glass Pills
          Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(GlassFillElevated)
                .border(1.dp, SpecularBorderBrush, CircleShape)
                .clickable {
                  val playable = tracks.filter { !it.videoId.isNullOrBlank() }
                  if (playable.isNotEmpty()) {
                    onPlayTrack(playable.random(), playable, title)
                  }
                },
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = TextPrimary, modifier = Modifier.size(21.dp))
            }

            Box(
              modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable {
                  val first = tracks.firstOrNull { !it.videoId.isNullOrBlank() }
                  if (first != null) onPlayTrack(first, tracks, title)
                },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play",
                tint = Color.Black,
                modifier = Modifier.size(34.dp),
              )
            }

            Box(
              modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(GlassFillElevated)
                .border(1.dp, SpecularBorderBrush, CircleShape)
                .clickable {
                  val first = tracks.firstOrNull { !it.videoId.isNullOrBlank() }
                  if (first != null) onStartRadio(first)
                },
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.Radio, contentDescription = "Station Radio", tint = TextPrimary, modifier = Modifier.size(21.dp))
            }
          }
        }
      }
    }

    // Tracklist
    if (tracks.isNotEmpty()) {
      item {
        Text(
          text = if (isArtist) "Top Songs" else "Tracks",
          style = MaterialTheme.typography.headlineMedium,
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }

      itemsIndexed(tracks) { idx, track ->
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
          TrackGlassRow(
            track = track,
            rank = idx + 1,
            isCurrent = player.currentTrack?.videoId == track.videoId,
            isPlaying = player.isPlaying,
            isFavorite = isFavoriteFn(track.videoId),
            onPlay = { onPlayTrack(track, tracks, title) },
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

    // Artist Albums / Singles / Related
    if (isArtist) {
      val albums = detail.artist?.albums.orEmpty()
      if (albums.isNotEmpty()) {
        item {
          Column(
            modifier = Modifier.padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Albums",
              style = MaterialTheme.typography.headlineMedium,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
            LazyRow(
              contentPadding = PaddingValues(horizontal = 16.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(albums) { alb ->
                MediaArtworkCard(
                  item = alb.copy(resultType = "album"),
                  onClick = { onOpenItem(alb.copy(resultType = "album")) },
                )
              }
            }
          }
        }
      }

      val singles = detail.artist?.singles.orEmpty()
      if (singles.isNotEmpty()) {
        item {
          Column(
            modifier = Modifier.padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Singles & EPs",
              style = MaterialTheme.typography.headlineMedium,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
            LazyRow(
              contentPadding = PaddingValues(horizontal = 16.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(singles) { single ->
                MediaArtworkCard(
                  item = single.copy(resultType = "album"),
                  onClick = { onOpenItem(single.copy(resultType = "album")) },
                )
              }
            }
          }
        }
      }

      val related = detail.artist?.related.orEmpty()
      if (related.isNotEmpty()) {
        item {
          Column(
            modifier = Modifier.padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Fans Also Like",
              style = MaterialTheme.typography.headlineMedium,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
            LazyRow(
              contentPadding = PaddingValues(horizontal = 16.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(related) { rel ->
                MediaArtworkCard(
                  item = rel.copy(resultType = "artist"),
                  onClick = { onOpenItem(rel.copy(resultType = "artist")) },
                )
              }
            }
          }
        }
      }
    }
  }
}
