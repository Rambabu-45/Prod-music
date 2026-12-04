package com.glassmusic.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.player.PlayerUiState
import com.glassmusic.app.ui.AppUiState
import com.glassmusic.app.ui.components.CoverArtwork
import com.glassmusic.app.ui.components.GlassFilterPill
import com.glassmusic.app.ui.components.LiquidGlassCard
import com.glassmusic.app.ui.components.MediaArtworkCard
import com.glassmusic.app.ui.components.SpecularBorderBrush
import com.glassmusic.app.ui.components.TrackGlassRow
import com.glassmusic.app.ui.theme.AppleCrimson
import com.glassmusic.app.ui.theme.GlassFillElevated
import com.glassmusic.app.ui.theme.TextPrimary
import com.glassmusic.app.ui.theme.TextSecondary
import com.glassmusic.app.ui.theme.TextTertiary

private val SEARCH_FILTERS = listOf(
  null to "All",
  "songs" to "Songs",
  "albums" to "Albums",
  "artists" to "Artists",
  "playlists" to "Playlists",
)

private val STARTER_CHIPS = listOf(
  "Daft Punk",
  "The Weeknd",
  "Arijit Singh",
  "Taylor Swift",
  "Lo-Fi Beats",
  "Hans Zimmer",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
  ui: AppUiState,
  player: PlayerUiState,
  isFavoriteFn: (String?) -> Boolean,
  onQueryChange: (String) -> Unit,
  onSearchSubmit: (String) -> Unit,
  onSelectFilter: (String?) -> Unit,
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
  val keyboard = LocalSoftwareKeyboardController.current
  val playable = ui.searchResults.filter { !it.videoId.isNullOrBlank() }
  val nonPlayable = ui.searchResults.filter { it.videoId.isNullOrBlank() }
  val topResult = ui.searchResults.firstOrNull()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 18.dp, bottom = bottomPadding, start = 16.dp, end = 16.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    item {
      Text("Search", style = MaterialTheme.typography.displayLarge)
    }

    // Frosted Search Pill Capsule (matching Stitch Search design)
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(CircleShape)
          .background(GlassFillElevated)
          .border(1.dp, SpecularBorderBrush, CircleShape)
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
          if (ui.searchQuery.isEmpty()) {
            Text("Songs, artists, albums, lyrics...", color = TextTertiary, fontSize = 15.sp)
          }
          BasicTextField(
            value = ui.searchQuery,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = TextPrimary, fontSize = 15.sp),
            cursorBrush = SolidColor(AppleCrimson),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
              onSearch = {
                keyboard?.hide()
                onSearchSubmit(ui.searchQuery)
              },
            ),
            modifier = Modifier.fillMaxWidth(),
          )
        }
        if (ui.searchQuery.isNotEmpty()) {
          IconButton(
            onClick = { onQueryChange("") },
            modifier = Modifier.size(28.dp),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(17.dp))
          }
        }
      }
    }

    // Filter Chips
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(SEARCH_FILTERS) { (filterKey, label) ->
          GlassFilterPill(
            label = label,
            selected = ui.searchFilter == filterKey,
            onClick = { onSelectFilter(filterKey) },
          )
        }
      }
    }

    if (ui.searchQuery.isBlank() && ui.searchResults.isEmpty()) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Try Searching", style = MaterialTheme.typography.titleLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            STARTER_CHIPS.forEach { term ->
              GlassFilterPill(
                label = term,
                selected = false,
                onClick = { onSearchSubmit(term) },
              )
            }
          }
        }
      }
    }

    if (ui.searchLoading) {
      item {
        Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = AppleCrimson)
        }
      }
    }

    if (ui.searchError != null) {
      item {
        LiquidGlassCard(shape = RoundedCornerShape(18.dp)) {
          Text(
            text = ui.searchError,
            color = Color(0xFFFCA5A5),
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    }

    // Top Result Hero Card
    if (!ui.searchLoading && topResult != null) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Top Result", style = MaterialTheme.typography.headlineMedium)
          LiquidGlassCard(
            shape = RoundedCornerShape(22.dp),
            fill = GlassFillElevated,
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                if (!topResult.videoId.isNullOrBlank()) {
                  onPlayTrack(topResult, playable, "Search")
                } else {
                  onOpenItem(topResult)
                }
              },
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CoverArtwork(
                url = topResult.thumbnail,
                contentDescription = topResult.title,
                shape = RoundedCornerShape(14.dp),
                isArtist = topResult.resultType == "artist",
                modifier = Modifier.size(72.dp),
              )
              Spacer(Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = topResult.resultType.uppercase(),
                  color = AppleCrimson,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.8.sp,
                )
                Text(
                  text = topResult.title,
                  style = MaterialTheme.typography.titleLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = topResult.displaySubtitle(),
                  style = MaterialTheme.typography.bodyMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(Modifier.width(10.dp))
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(AppleCrimson)
                  .clickable {
                    if (!topResult.videoId.isNullOrBlank()) {
                      onPlayTrack(topResult, playable, "Search")
                    } else {
                      onOpenItem(topResult)
                    }
                  },
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(24.dp))
              }
            }
          }
        }
      }
    }

    if (!ui.searchLoading && playable.isNotEmpty()) {
      item {
        Text("Songs & Videos", style = MaterialTheme.typography.headlineMedium)
      }
      items(playable) { track ->
        TrackGlassRow(
          track = track,
          isCurrent = player.currentTrack?.videoId == track.videoId,
          isPlaying = player.isPlaying,
          isFavorite = isFavoriteFn(track.videoId),
          onPlay = { onPlayTrack(track, playable, "Search") },
          onToggleFavorite = { onToggleFavorite(track) },
          onAddToQueue = { onAddToQueue(track) },
          onAddToPlaylist = { onAddToPlaylist(track) },
          onStartRadio = { onStartRadio(track) },
          onOpenAlbum = track.album?.id?.let { id -> { onOpenAlbum(id) } },
          onOpenArtist = track.artists.firstOrNull()?.id?.let { id -> { onOpenArtist(id) } },
        )
      }
    }

    if (!ui.searchLoading && nonPlayable.isNotEmpty()) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Albums, Artists & Playlists", style = MaterialTheme.typography.headlineMedium)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(nonPlayable) { entry ->
              MediaArtworkCard(item = entry, onClick = { onOpenItem(entry) })
            }
          }
        }
      }
    }
  }
}
