package com.glassmusic.app.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.player.PlayerUiState
import com.glassmusic.app.player.RepeatModeState
import com.glassmusic.app.ui.components.CoverArtwork
import com.glassmusic.app.ui.components.LiquidGlassCard
import com.glassmusic.app.ui.components.SpecularBorderBrush
import com.glassmusic.app.ui.components.formatDurationMs
import com.glassmusic.app.ui.theme.AppleCrimson
import com.glassmusic.app.ui.theme.AppleObsidian
import com.glassmusic.app.ui.theme.GlassFill
import com.glassmusic.app.ui.theme.GlassFillElevated
import com.glassmusic.app.ui.theme.TextPrimary
import com.glassmusic.app.ui.theme.TextSecondary

enum class PlayerSheetTab(val label: String) {
  ARTWORK("Artwork"),
  LYRICS("Lyrics"),
  UP_NEXT("Up Next"),
}

@Composable
fun NowPlayingSheet(
  player: PlayerUiState,
  isFavorite: Boolean,
  onDismiss: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrevious: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleFavorite: (MediaItem) -> Unit,
  onStartRadio: (MediaItem) -> Unit,
  onSelectQueueIndex: (Int) -> Unit,
) {
  BackHandler(onBack = onDismiss)

  val track = player.currentTrack ?: return
  var activeTab by remember { mutableStateOf(PlayerSheetTab.ARTWORK) }

  val c1 by animateColorAsState(player.palette.primary, tween(900), label = "np_c1")
  val c2 by animateColorAsState(player.palette.secondary, tween(1100), label = "np_c2")

  val lines = player.lyrics?.lines.orEmpty()
  val hasTimestamps = player.lyrics?.hasTimestamps == true
  val activeLineIndex = remember(lines, hasTimestamps, player.positionMs) {
    if (!hasTimestamps || lines.isEmpty()) -1
    else lines.indexOfLast { it.startTimeMs != null && player.positionMs >= it.startTimeMs }
  }
  val inlineLyricText = when {
    activeLineIndex in lines.indices -> lines[activeLineIndex].text
    lines.isNotEmpty() -> lines.firstOrNull { it.text.isNotBlank() }?.text
    else -> null
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(AppleObsidian),
  ) {
    // Full-bleed blurred album artwork + BitChord/Apple Music adaptive gradient mesh
    if (!track.thumbnail.isNullOrBlank()) {
      val imgModifier = Modifier
        .fillMaxSize()
        .alpha(0.55f)
        .let { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) it.blur(64.dp) else it }
      AsyncImage(
        model = track.thumbnail,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = imgModifier,
      )
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              c1.copy(alpha = 0.42f),
              c2.copy(alpha = 0.36f),
              Color(0xD90A0A10),
              AppleObsidian,
            ),
          ),
        ),
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp),
    ) {
      // Top Drag Handle + Minimize + Segmented Pill Switcher
      Spacer(Modifier.height(6.dp))
      Box(
        modifier = Modifier
          .align(Alignment.CenterHorizontally)
          .width(42.dp)
          .height(4.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.34f))
          .clickable(onClick = onDismiss),
      )

      Spacer(Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
          Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize", tint = Color.White, modifier = Modifier.size(26.dp))
        }

        // Segmented Liquid Glass Pill Switcher
        Row(
          modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, SpecularBorderBrush, CircleShape)
            .padding(3.dp),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          PlayerSheetTab.entries.forEach { tab ->
            val selected = tab == activeTab
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                .clickable { activeTab = tab }
                .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
              Text(
                text = tab.label,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              )
            }
          }
        }

        Spacer(Modifier.size(36.dp))
      }

      Text(
        text = "Playing from ${player.playingFrom}",
        color = Color.White.copy(alpha = 0.62f),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
          .align(Alignment.CenterHorizontally)
          .padding(top = 4.dp),
      )

      Spacer(Modifier.height(12.dp))

      AnimatedContent(
        targetState = activeTab,
        modifier = Modifier.weight(1f),
        label = "player_tab_anim",
      ) { currentTab ->
        when (currentTab) {
          PlayerSheetTab.ARTWORK -> ArtworkPlayerPane(
            track = track,
            player = player,
            isFavorite = isFavorite,
            inlineLyricText = inlineLyricText,
            lines = lines.map { it.text },
            activeLineIndex = activeLineIndex,
            onTogglePlayPause = onTogglePlayPause,
            onNext = onNext,
            onPrevious = onPrevious,
            onSeekTo = onSeekTo,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onToggleFavorite = { onToggleFavorite(track) },
            onStartRadio = { onStartRadio(track) },
            onOpenLyrics = { activeTab = PlayerSheetTab.LYRICS },
          )

          PlayerSheetTab.LYRICS -> LyricsPlayerPane(
            track = track,
            player = player,
            activeLineIndex = activeLineIndex,
            onSeekTo = onSeekTo,
          )

          PlayerSheetTab.UP_NEXT -> QueuePlayerPane(
            player = player,
            onSelectQueueIndex = onSelectQueueIndex,
          )
        }
      }
    }
  }
}

@Composable
private fun ArtworkPlayerPane(
  track: MediaItem,
  player: PlayerUiState,
  isFavorite: Boolean,
  inlineLyricText: String?,
  lines: List<String>,
  activeLineIndex: Int,
  onTogglePlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrevious: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleFavorite: () -> Unit,
  onStartRadio: () -> Unit,
  onOpenLyrics: () -> Unit,
) {
  val artScale by animateFloatAsState(
    targetValue = if (player.isPlaying) 1.0f else 0.92f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "art_scale",
  )

  val durationMs = player.durationMs.coerceAtLeast(1000L)
  var isDragging by remember { mutableStateOf(false) }
  var dragFraction by remember { mutableFloatStateOf(0f) }
  val currentFraction = if (isDragging) {
    dragFraction
  } else {
    (player.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Spacer(Modifier.height(10.dp))

    Box(
      modifier = Modifier
        .size(296.dp)
        .scale(artScale)
        .shadow(32.dp, RoundedCornerShape(24.dp)),
    ) {
      CoverArtwork(
        url = track.thumbnail,
        contentDescription = track.title,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxSize(),
      )
    }

    Spacer(Modifier.height(24.dp))

    // Title + Artist + Favorite + Radio
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          color = Color.White,
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = track.displaySubtitle(),
          color = Color.White.copy(alpha = 0.72f),
          fontSize = 15.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, SpecularBorderBrush, CircleShape)
            .clickable(onClick = onToggleFavorite),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = "Favorite",
            tint = if (isFavorite) AppleCrimson else Color.White,
            modifier = Modifier.size(19.dp),
          )
        }

        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, SpecularBorderBrush, CircleShape)
            .clickable(onClick = onStartRadio),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Radio, contentDescription = "Radio", tint = Color.White, modifier = Modifier.size(19.dp))
        }
      }
    }

    // BitChord Signature Inline Live Lyric Strip right above scrubber
    if (!inlineLyricText.isNullOrBlank()) {
      Spacer(Modifier.height(14.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .clickable(onClick = onOpenLyrics)
          .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = inlineLyricText,
          color = Color.White.copy(alpha = 0.88f),
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = "Open Lyrics",
          tint = Color.White.copy(alpha = 0.7f),
          modifier = Modifier.size(18.dp),
        )
      }
    }

    Spacer(Modifier.height(10.dp))

    // Scrubber Slider
    Slider(
      value = currentFraction,
      onValueChange = { frac ->
        isDragging = true
        dragFraction = frac
      },
      onValueChangeFinished = {
        onSeekTo((dragFraction * durationMs).toLong())
        isDragging = false
      },
      colors = SliderDefaults.colors(
        thumbColor = Color.White,
        activeTrackColor = Color.White,
        inactiveTrackColor = Color.White.copy(alpha = 0.24f),
      ),
      modifier = Modifier.fillMaxWidth(),
    )

    val shownPosition = if (isDragging) (dragFraction * durationMs).toLong() else player.positionMs
    val remainingMs = (durationMs - shownPosition).coerceAtLeast(0L)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = formatDurationMs(shownPosition),
        color = Color.White.copy(alpha = 0.65f),
        fontSize = 12.sp,
      )
      Text(
        text = "-${formatDurationMs(remainingMs)}",
        color = Color.White.copy(alpha = 0.65f),
        fontSize = 12.sp,
      )
    }

    Spacer(Modifier.height(12.dp))

    // Transport Controls Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onToggleShuffle) {
        Icon(
          imageVector = Icons.Rounded.Shuffle,
          contentDescription = "Shuffle",
          tint = if (player.shuffle) AppleCrimson else Color.White.copy(alpha = 0.72f),
          modifier = Modifier.size(22.dp),
        )
      }

      IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
        Icon(
          imageVector = Icons.Rounded.FastRewind,
          contentDescription = "Previous",
          tint = Color.White,
          modifier = Modifier.size(34.dp),
        )
      }

      Box(
        modifier = Modifier
          .size(68.dp)
          .clip(CircleShape)
          .background(GlassFillElevated)
          .border(1.dp, SpecularBorderBrush, CircleShape)
          .clickable(onClick = onTogglePlayPause),
        contentAlignment = Alignment.Center,
      ) {
        if (player.isBuffering) {
          CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
        } else {
          Icon(
            imageVector = if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (player.isPlaying) "Pause" else "Play",
            tint = Color.White,
            modifier = Modifier.size(34.dp),
          )
        }
      }

      IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
        Icon(
          imageVector = Icons.Rounded.FastForward,
          contentDescription = "Next",
          tint = Color.White,
          modifier = Modifier.size(34.dp),
        )
      }

      IconButton(onClick = onCycleRepeat) {
        Icon(
          imageVector = if (player.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
          contentDescription = "Repeat",
          tint = if (player.repeatMode != RepeatModeState.OFF) AppleCrimson else Color.White.copy(alpha = 0.72f),
          modifier = Modifier.size(22.dp),
        )
      }
    }

    // Synced Lyrics Frosted Preview Card (matching Stitch Now Playing bottom card)
    if (lines.isNotEmpty()) {
      Spacer(Modifier.height(18.dp))
      val previewStart = activeLineIndex.coerceAtLeast(0)
      val previewLines = lines.drop(previewStart).take(3)
      LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        fill = Color.White.copy(alpha = 0.09f),
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onOpenLyrics),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Synced Lyrics",
              color = Color.White.copy(alpha = 0.65f),
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Icon(
              imageVector = Icons.Rounded.OpenInFull,
              contentDescription = "Expand Lyrics",
              tint = Color.White.copy(alpha = 0.65f),
              modifier = Modifier.size(15.dp),
            )
          }

          previewLines.forEachIndexed { idx, line ->
            Text(
              text = line,
              color = if (idx == 0) Color.White else Color.White.copy(alpha = 0.45f),
              fontSize = if (idx == 0) 16.sp else 14.5.sp,
              fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.SemiBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    if (player.errorMessage != null) {
      Spacer(Modifier.height(12.dp))
      Text(
        text = player.errorMessage,
        color = Color(0xFFFCA5A5),
        fontSize = 12.5.sp,
      )
    }

    Spacer(Modifier.height(22.dp))
  }
}

@Composable
private fun LyricsPlayerPane(
  track: MediaItem,
  player: PlayerUiState,
  activeLineIndex: Int,
  onSeekTo: (Long) -> Unit,
) {
  val listState = rememberLazyListState()
  LaunchedEffect(activeLineIndex) {
    if (activeLineIndex >= 0) {
      listState.animateScrollToItem((activeLineIndex - 1).coerceAtLeast(0))
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // BitChord Left-Screen Style Mini Track Header inside Lyrics
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CoverArtwork(
        url = track.thumbnail,
        contentDescription = track.title,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.size(44.dp),
      )
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = track.displaySubtitle(),
          color = Color.White.copy(alpha = 0.65f),
          fontSize = 13.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Spacer(Modifier.height(8.dp))

    when {
      player.lyricsLoading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = Color.White)
        }
      }
      player.lyrics?.available != true || player.lyrics.lines.isEmpty() -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(36.dp))
            Text("No lyrics available", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("YouTube Music did not return lyrics for this track.", color = Color.White.copy(alpha = 0.65f), fontSize = 13.5.sp)
          }
        }
      }
      else -> {
        val lines = player.lyrics.lines
        val hasTs = player.lyrics.hasTimestamps
        LazyColumn(
          state = listState,
          contentPadding = PaddingValues(vertical = 24.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          itemsIndexed(lines) { idx, line ->
            val active = !hasTs || idx == activeLineIndex
            val targetAlpha = if (active) 1f else 0.36f
            val scale by animateFloatAsState(if (hasTs && idx == activeLineIndex) 1.03f else 1.0f, label = "lyr_scale")
            Text(
              text = line.text.ifBlank { " " },
              color = Color.White.copy(alpha = targetAlpha),
              fontSize = if (hasTs) 25.sp else 20.sp,
              lineHeight = if (hasTs) 33.sp else 28.sp,
              fontWeight = FontWeight.ExtraBold,
              modifier = Modifier
                .fillMaxWidth()
                .scale(scale)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = line.startTimeMs != null) {
                  line.startTimeMs?.let(onSeekTo)
                }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            )
          }

          if (!player.lyrics.source.isNullOrBlank()) {
            item {
              Text(
                text = player.lyrics.source,
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 12.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QueuePlayerPane(
  player: PlayerUiState,
  onSelectQueueIndex: (Int) -> Unit,
) {
  LazyColumn(
    contentPadding = PaddingValues(vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    itemsIndexed(player.queue) { idx, item ->
      val isCurrent = idx == player.queueIndex
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(if (isCurrent) AppleCrimson.copy(alpha = 0.25f) else GlassFill)
          .border(1.dp, SpecularBorderBrush, RoundedCornerShape(16.dp))
          .clickable { onSelectQueueIndex(idx) }
          .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CoverArtwork(
          url = item.thumbnail,
          contentDescription = item.title,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.title,
            color = if (isCurrent) AppleCrimson else TextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = item.displaySubtitle(),
            color = TextSecondary,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
