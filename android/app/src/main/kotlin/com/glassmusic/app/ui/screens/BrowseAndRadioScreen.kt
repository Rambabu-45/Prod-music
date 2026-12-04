package com.glassmusic.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.player.PlayerUiState
import com.glassmusic.app.ui.AppUiState
import com.glassmusic.app.ui.components.GlassFilterPill
import com.glassmusic.app.ui.components.MediaArtworkCard
import com.glassmusic.app.ui.components.TrackGlassRow
import com.glassmusic.app.ui.theme.AppleCrimson
import com.glassmusic.app.ui.theme.TextTertiary

private val CHART_COUNTRIES = listOf(
  "ZZ" to "Global",
  "US" to "United States",
  "IN" to "India",
  "GB" to "UK",
  "JP" to "Japan",
  "KR" to "Korea",
  "DE" to "Germany",
  "BR" to "Brazil",
)

@Composable
fun BrowseChartsScreen(
  ui: AppUiState,
  player: PlayerUiState,
  isFavoriteFn: (String?) -> Boolean,
  onSelectCountry: (String) -> Unit,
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
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 18.dp, bottom = bottomPadding, start = 16.dp, end = 16.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Browse & Charts", style = MaterialTheme.typography.displayLarge)
        if (ui.browseLoading) {
          CircularProgressIndicator(color = AppleCrimson, strokeWidth = 2.dp, modifier = Modifier.height(22.dp))
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(CHART_COUNTRIES) { (code, name) ->
          GlassFilterPill(
            label = name,
            selected = ui.chartCountry == code,
            onClick = { onSelectCountry(code) },
          )
        }
      }
    }

    ui.chartSections.forEach { section ->
      val hasTracks = section.items.any { !it.videoId.isNullOrBlank() }
      item {
        Text(section.title, style = MaterialTheme.typography.headlineMedium)
      }
      if (hasTracks) {
        val playable = section.items.filter { !it.videoId.isNullOrBlank() }
        itemsIndexed(playable.take(20)) { idx, track ->
          TrackGlassRow(
            track = track,
            rank = idx + 1,
            isCurrent = player.currentTrack?.videoId == track.videoId,
            isPlaying = player.isPlaying,
            isFavorite = isFavoriteFn(track.videoId),
            onPlay = { onPlayTrack(track, playable, section.title) },
            onToggleFavorite = { onToggleFavorite(track) },
            onAddToQueue = { onAddToQueue(track) },
            onAddToPlaylist = { onAddToPlaylist(track) },
            onStartRadio = { onStartRadio(track) },
            onOpenAlbum = track.album?.id?.let { id -> { onOpenAlbum(id) } },
            onOpenArtist = track.artists.firstOrNull()?.id?.let { id -> { onOpenArtist(id) } },
          )
        }
      } else {
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(section.items.take(20)) { item ->
              MediaArtworkCard(
                item = item,
                onClick = { onOpenItem(item) },
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RadioMoodsScreen(
  ui: AppUiState,
  onSelectMood: (String, String) -> Unit,
  onOpenItem: (MediaItem) -> Unit,
  bottomPadding: Dp,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 18.dp, bottom = bottomPadding, start = 16.dp, end = 16.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    item {
      Text("Moods & Radio", style = MaterialTheme.typography.displayLarge)
    }

    if (ui.moodLoading && ui.moods.isEmpty()) {
      item {
        Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = AppleCrimson)
        }
      }
    }

    ui.moods.forEach { category ->
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = category.title.uppercase(),
            color = TextTertiary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            category.items.forEach { mood ->
              GlassFilterPill(
                label = mood.title,
                selected = ui.selectedMoodParams == mood.params,
                onClick = { onSelectMood(mood.params, mood.title) },
              )
            }
          }
        }
      }
    }

    if (ui.selectedMoodTitle.isNotBlank()) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(ui.selectedMoodTitle, style = MaterialTheme.typography.headlineMedium)
          if (ui.moodLoading) {
            CircularProgressIndicator(color = AppleCrimson, strokeWidth = 2.dp, modifier = Modifier.height(20.dp))
          }
        }
      }

      val chunked = ui.moodPlaylists.chunked(2)
      items(chunked) { pair ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          pair.forEach { pl ->
            Box(modifier = Modifier.weight(1f)) {
              MediaArtworkCard(
                item = pl,
                cardWidth = 180.dp,
                onClick = { onOpenItem(pl) },
              )
            }
          }
          if (pair.size == 1) {
            Box(modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}
