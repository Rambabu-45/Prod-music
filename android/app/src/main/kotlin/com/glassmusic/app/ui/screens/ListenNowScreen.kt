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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.player.PlayerUiState
import com.glassmusic.app.ui.AppUiState
import com.glassmusic.app.ui.components.CoverArtwork
import com.glassmusic.app.ui.components.LiquidGlassCard
import com.glassmusic.app.ui.components.MediaArtworkCard
import com.glassmusic.app.ui.components.SpecularBorderBrush
import com.glassmusic.app.ui.components.TrackGlassRow
import com.glassmusic.app.ui.theme.AppleCrimson
import com.glassmusic.app.ui.theme.ConnectedGreen
import com.glassmusic.app.ui.theme.GlassFillElevated
import com.glassmusic.app.ui.theme.TextPrimary
import com.glassmusic.app.ui.theme.TextSecondary

@Composable
fun ListenNowScreen(
  ui: AppUiState,
  player: PlayerUiState,
  isFavoriteFn: (String?) -> Boolean,
  onPlayTrack: (MediaItem, List<MediaItem>, String) -> Unit,
  onOpenItem: (MediaItem) -> Unit,
  onOpenAlbum: (String) -> Unit,
  onOpenArtist: (String) -> Unit,
  onToggleFavorite: (MediaItem) -> Unit,
  onAddToQueue: (MediaItem) -> Unit,
  onAddToPlaylist: (MediaItem) -> Unit,
  onStartRadio: (MediaItem) -> Unit,
  onSeeAllCharts: () -> Unit,
  onOpenSettings: () -> Unit,
  onRetry: () -> Unit,
  bottomPadding: androidx.compose.ui.unit.Dp,
  modifier: Modifier = Modifier,
) {
  val playableChartTracks = ui.chartSections
    .firstOrNull { section -> section.items.any { !it.videoId.isNullOrBlank() } }
    ?.items
    ?.filter { !it.videoId.isNullOrBlank() }
    .orEmpty()

  val heroTrack = playableChartTracks.firstOrNull()
    ?: ui.homeShelves.firstOrNull()?.contents?.firstOrNull { !it.videoId.isNullOrBlank() }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 18.dp, bottom = bottomPadding, start = 16.dp, end = 16.dp),
    verticalArrangement = Arrangement.spacedBy(24.dp),
  ) {
    // Editorial Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = "Listen Now", style = MaterialTheme.typography.displayLarge)

        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(GlassFillElevated)
            .border(1.dp, SpecularBorderBrush, CircleShape)
            .clickable(onClick = onOpenSettings),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (ui.authStatus.authenticated) Icons.Rounded.AccountCircle else Icons.Rounded.Settings,
            contentDescription = "Server & Account",
            tint = if (ui.authStatus.authenticated) ConnectedGreen else TextPrimary,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }

    if (ui.homeLoading && playableChartTracks.isEmpty() && ui.homeShelves.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(color = AppleCrimson)
            Text("Tuning into YouTube Music...", color = TextSecondary, fontSize = 13.5.sp)
          }
        }
      }
    } else if (ui.homeError != null && playableChartTracks.isEmpty() && ui.homeShelves.isEmpty()) {
      item {
        LiquidGlassCard(shape = RoundedCornerShape(24.dp)) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text("Backend Connection Needed", style = MaterialTheme.typography.titleLarge)
            Text(ui.homeError, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(AppleCrimson)
                  .clickable(onClick = onOpenSettings)
                  .padding(horizontal = 16.dp, vertical = 9.dp),
              ) {
                Text("Configure Server", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
              }
              IconButton(onClick = onRetry) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Retry", tint = TextPrimary)
              }
            }
          }
        }
      }
    }

    // Spotlight Hero Glass Card (matching Stitch Listen Now mockup)
    if (heroTrack != null) {
      item {
        LiquidGlassCard(
          shape = RoundedCornerShape(26.dp),
          fill = Color(0x1CFFFFFF),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.verticalGradient(
                  listOf(AppleCrimson.copy(alpha = 0.22f), Color.Transparent),
                ),
              )
              .padding(18.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(220.dp)
                  .shadow(18.dp, RoundedCornerShape(20.dp)),
              ) {
                CoverArtwork(
                  url = heroTrack.thumbnail,
                  contentDescription = heroTrack.title,
                  shape = RoundedCornerShape(20.dp),
                  modifier = Modifier.fillMaxSize(),
                )

                Box(
                  modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                  Text(
                    text = "Trending Spotlight",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }

              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "Featured Now · YouTube Music",
                  color = AppleCrimson,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = heroTrack.title,
                  style = MaterialTheme.typography.headlineMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = heroTrack.displaySubtitle(),
                  style = MaterialTheme.typography.bodyMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(
                  modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(AppleCrimson)
                    .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                    .clickable {
                      onPlayTrack(heroTrack, playableChartTracks, "Spotlight Now")
                    }
                    .padding(vertical = 12.dp),
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Play Now", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Row(
                  modifier = Modifier
                    .weight(0.7f)
                    .clip(CircleShape)
                    .background(GlassFillElevated)
                    .border(1.dp, SpecularBorderBrush, CircleShape)
                    .clickable { onStartRadio(heroTrack) }
                    .padding(vertical = 12.dp),
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Rounded.Radio, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Radio", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
              }
            }
          }
        }
      }
    }

    // Home Shelves Carousels
    ui.homeShelves.forEach { shelf ->
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(text = shelf.title, style = MaterialTheme.typography.headlineMedium)
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(shelf.contents.take(12)) { entry ->
              MediaArtworkCard(
                item = entry,
                onClick = {
                  if (!entry.videoId.isNullOrBlank() && entry.browseId == null && entry.playlistId == null) {
                    onPlayTrack(entry, shelf.contents.filter { !it.videoId.isNullOrBlank() }, shelf.title)
                  } else {
                    onOpenItem(entry)
                  }
                },
                onPlayClick = if (!entry.videoId.isNullOrBlank()) {
                  { onPlayTrack(entry, shelf.contents.filter { !it.videoId.isNullOrBlank() }, shelf.title) }
                } else {
                  null
                },
              )
            }
          }
        }
      }
    }

    // Numbered Charts Track Rows
    if (playableChartTracks.isNotEmpty()) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(text = "Top Charts", style = MaterialTheme.typography.headlineMedium)
          Text(
            text = "See All",
            color = AppleCrimson,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier.clickable(onClick = onSeeAllCharts),
          )
        }
      }

      itemsIndexed(playableChartTracks.take(10)) { index, track ->
        TrackGlassRow(
          track = track,
          rank = index + 1,
          isCurrent = player.currentTrack?.videoId == track.videoId,
          isPlaying = player.isPlaying,
          isFavorite = isFavoriteFn(track.videoId),
          onPlay = { onPlayTrack(track, playableChartTracks, "Top Charts") },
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
