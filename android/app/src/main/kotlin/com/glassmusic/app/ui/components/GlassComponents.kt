package com.glassmusic.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.player.AdaptivePalette
import com.glassmusic.app.ui.theme.AppleCrimson
import com.glassmusic.app.ui.theme.AppleObsidian
import com.glassmusic.app.ui.theme.AppleSurfaceHigh
import com.glassmusic.app.ui.theme.GlassFill
import com.glassmusic.app.ui.theme.GlassFillElevated
import com.glassmusic.app.ui.theme.GlassStrokeBottom
import com.glassmusic.app.ui.theme.GlassStrokeTop
import com.glassmusic.app.ui.theme.TextPrimary
import com.glassmusic.app.ui.theme.TextSecondary
import com.glassmusic.app.ui.theme.TextTertiary
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials

val SpecularBorderBrush: Brush = Brush.verticalGradient(
  colors = listOf(GlassStrokeTop, GlassStrokeBottom),
)

@Composable
fun AmbientGlassBackdrop(
  palette: AdaptivePalette,
  modifier: Modifier = Modifier,
) {
  val c1 by animateColorAsState(palette.primary, tween(900), label = "c1")
  val c2 by animateColorAsState(palette.secondary, tween(1100), label = "c2")
  val c3 by animateColorAsState(palette.tertiary, tween(1200), label = "c3")

  Canvas(modifier = modifier.fillMaxSize().background(AppleObsidian)) {
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(c1.copy(alpha = 0.34f), Color.Transparent),
        center = Offset(size.width * 0.15f, size.height * 0.12f),
        radius = size.maxDimension * 0.65f,
      ),
      center = Offset(size.width * 0.15f, size.height * 0.12f),
      radius = size.maxDimension * 0.65f,
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(c2.copy(alpha = 0.28f), Color.Transparent),
        center = Offset(size.width * 0.9f, size.height * 0.85f),
        radius = size.maxDimension * 0.62f,
      ),
      center = Offset(size.width * 0.9f, size.height * 0.85f),
      radius = size.maxDimension * 0.62f,
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(c3.copy(alpha = 0.18f), Color.Transparent),
        center = Offset(size.width * 0.72f, size.height * 0.36f),
        radius = size.maxDimension * 0.45f,
      ),
      center = Offset(size.width * 0.72f, size.height * 0.36f),
      radius = size.maxDimension * 0.45f,
    )
  }
}

@Composable
fun HazeGlassSurface(
  hazeState: HazeState,
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(24.dp),
  tint: Color = Color(0xA616161F),
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .shadow(elevation = 16.dp, shape = shape, ambientColor = Color.Black, spotColor = Color.Black)
      .clip(shape)
      .hazeBlur(
        input = HazeInput.Sources(hazeState),
        style = HazeMaterials.thin(),
      )
      .background(tint)
      .border(1.dp, SpecularBorderBrush, shape),
    content = content,
  )
}

@Composable
fun LiquidGlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(20.dp),
  fill: Color = GlassFill,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .clip(shape)
      .background(fill)
      .border(1.dp, SpecularBorderBrush, shape),
    content = content,
  )
}

@Composable
fun GlassFilterPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = if (selected) AppleCrimson else GlassFillElevated
  val border = if (selected) Brush.verticalGradient(listOf(Color.White.copy(0.45f), AppleCrimson)) else SpecularBorderBrush
  Box(
    modifier = modifier
      .clip(CircleShape)
      .background(bg)
      .border(1.dp, border, CircleShape)
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = TextPrimary,
      fontSize = 13.sp,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
      maxLines = 1,
    )
  }
}

@Composable
fun CoverArtwork(
  url: String?,
  contentDescription: String,
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(14.dp),
  isArtist: Boolean = false,
) {
  val finalShape = if (isArtist) CircleShape else shape
  Box(
    modifier = modifier
      .clip(finalShape)
      .background(AppleSurfaceHigh),
    contentAlignment = Alignment.Center,
  ) {
    if (!url.isNullOrBlank()) {
      AsyncImage(
        model = url,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = if (isArtist) Icons.Rounded.Person else Icons.Rounded.Album,
        contentDescription = null,
        tint = TextTertiary,
        modifier = Modifier.size(32.dp),
      )
    }
  }
}

@Composable
fun MediaArtworkCard(
  item: MediaItem,
  onClick: () -> Unit,
  onPlayClick: (() -> Unit)? = null,
  cardWidth: Dp = 152.dp,
) {
  val isArtist = item.resultType == "artist"
  Column(
    modifier = Modifier
      .width(cardWidth)
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .padding(4.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .shadow(12.dp, if (isArtist) CircleShape else RoundedCornerShape(16.dp)),
    ) {
      CoverArtwork(
        url = item.thumbnail,
        contentDescription = item.title,
        shape = RoundedCornerShape(16.dp),
        isArtist = isArtist,
        modifier = Modifier.fillMaxSize(),
      )

      if (onPlayClick != null && !item.videoId.isNullOrBlank()) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(8.dp)
            .size(34.dp)
            .clip(CircleShape)
            .background(AppleCrimson.copy(alpha = 0.92f))
            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
            .clickable(onClick = onPlayClick),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Play",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(8.dp))
    Text(
      text = item.title,
      style = MaterialTheme.typography.titleMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = item.displaySubtitle(),
      style = MaterialTheme.typography.bodyMedium,
      fontSize = 12.5.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun TrackGlassRow(
  track: MediaItem,
  rank: Int? = null,
  isCurrent: Boolean,
  isPlaying: Boolean,
  isFavorite: Boolean,
  onPlay: () -> Unit,
  onToggleFavorite: () -> Unit,
  onAddToQueue: () -> Unit,
  onAddToPlaylist: () -> Unit,
  onStartRadio: () -> Unit,
  onOpenAlbum: (() -> Unit)? = null,
  onOpenArtist: (() -> Unit)? = null,
) {
  var menuExpanded by remember { mutableStateOf(false) }
  val fill = if (isCurrent) AppleCrimson.copy(alpha = 0.18f) else GlassFill

  LiquidGlassCard(
    shape = RoundedCornerShape(16.dp),
    fill = fill,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onPlay),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (rank != null) {
        Text(
          text = rank.toString(),
          color = if (rank == 1 || isCurrent) AppleCrimson else TextSecondary,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp,
          modifier = Modifier.width(26.dp),
        )
      }

      Box(modifier = Modifier.size(48.dp)) {
        CoverArtwork(
          url = track.thumbnail,
          contentDescription = track.title,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxSize(),
        )
        if (isCurrent) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .clip(RoundedCornerShape(10.dp))
              .background(Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = AppleCrimson,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = track.title,
            color = if (isCurrent) AppleCrimson else TextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (track.isExplicit) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
              Text(
                text = "E",
                color = TextSecondary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        val durationPart = track.duration ?: track.durationSeconds?.let { formatDurationSeconds(it) }
        val sub = listOfNotNull(
          track.displaySubtitle().takeIf { it.isNotBlank() },
          durationPart,
        ).joinToString(" · ")

        Text(
          text = sub,
          color = TextSecondary,
          fontSize = 12.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      IconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
        Icon(
          imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
          contentDescription = "Favorite",
          tint = if (isFavorite) AppleCrimson else TextTertiary,
          modifier = Modifier.size(18.dp),
        )
      }

      Box {
        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(34.dp)) {
          Icon(
            imageVector = Icons.Rounded.MoreHoriz,
            contentDescription = "More options",
            tint = TextSecondary,
            modifier = Modifier.size(19.dp),
          )
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
          containerColor = AppleSurfaceHigh,
        ) {
          DropdownMenuItem(
            text = { Text("Add to Up Next", color = TextPrimary) },
            onClick = {
              menuExpanded = false
              onAddToQueue()
            },
          )
          DropdownMenuItem(
            text = { Text("Add to Playlist", color = TextPrimary) },
            onClick = {
              menuExpanded = false
              onAddToPlaylist()
            },
          )
          DropdownMenuItem(
            text = { Text("Start Station Radio", color = TextPrimary) },
            onClick = {
              menuExpanded = false
              onStartRadio()
            },
          )
          if (onOpenAlbum != null) {
            DropdownMenuItem(
              text = { Text("Go to Album", color = TextPrimary) },
              onClick = {
                menuExpanded = false
                onOpenAlbum()
              },
            )
          }
          if (onOpenArtist != null) {
            DropdownMenuItem(
              text = { Text("Go to Artist", color = TextPrimary) },
              onClick = {
                menuExpanded = false
                onOpenArtist()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
fun FloatingMiniPlayer(
  hazeState: HazeState,
  track: MediaItem,
  isPlaying: Boolean,
  isBuffering: Boolean,
  progress: Float,
  onTap: () -> Unit,
  onTogglePlay: () -> Unit,
  onNext: () -> Unit,
  modifier: Modifier = Modifier,
) {
  HazeGlassSurface(
    hazeState = hazeState,
    shape = RoundedCornerShape(22.dp),
    tint = Color(0xB8181822),
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onTap),
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CoverArtwork(
          url = track.thumbnail,
          contentDescription = track.title,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.size(42.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = track.title,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = track.displaySubtitle(),
            color = TextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(onClick = onTogglePlay, modifier = Modifier.size(38.dp)) {
          if (isBuffering) {
            CircularProgressIndicator(
              color = AppleCrimson,
              strokeWidth = 2.dp,
              modifier = Modifier.size(20.dp),
            )
          } else {
            Icon(
              imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = if (isPlaying) "Pause" else "Play",
              tint = TextPrimary,
              modifier = Modifier.size(26.dp),
            )
          }
        }

        IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
          Icon(
            imageVector = Icons.Rounded.FastForward,
            contentDescription = "Next",
            tint = TextPrimary,
            modifier = Modifier.size(23.dp),
          )
        }
      }

      // Subtle hairline progress accent at bottom of mini player
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(2.5.dp)
          .background(Color.White.copy(alpha = 0.08f)),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(progress.coerceIn(0f, 1f))
            .height(2.5.dp)
            .background(AppleCrimson),
        )
      }
    }
  }
}

data class NavTabItem(
  val id: String,
  val label: String,
  val icon: ImageVector,
)

@Composable
fun FloatingBottomNavBar(
  hazeState: HazeState,
  tabs: List<NavTabItem>,
  selectedTab: String,
  onSelectTab: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  HazeGlassSurface(
    hazeState = hazeState,
    shape = RoundedCornerShape(30.dp),
    tint = Color(0xC214141C),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      tabs.forEach { tab ->
        val selected = tab.id == selectedTab
        val tint = if (selected) AppleCrimson else TextSecondary
        Column(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .clickable { onSelectTab(tab.id) }
            .padding(vertical = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(22.dp),
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = tab.label,
            color = tint,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
          )
        }
      }
    }
  }
}

fun formatDurationMs(ms: Long): String {
  if (ms <= 0L) return "0:00"
  return formatDurationSeconds((ms / 1000L).toInt())
}

fun formatDurationSeconds(totalSeconds: Int): String {
  val safe = totalSeconds.coerceAtLeast(0)
  val mins = safe / 60
  val secs = safe % 60
  return "$mins:${secs.toString().padStart(2, '0')}"
}
