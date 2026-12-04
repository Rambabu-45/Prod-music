package com.glassmusic.app.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.glassmusic.app.data.ApiClient
import com.glassmusic.app.data.LyricsResponse
import com.glassmusic.app.data.MediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class RepeatModeState { OFF, ALL, ONE }

data class AdaptivePalette(
  val primary: Color = Color(0xFFFA2D48),
  val secondary: Color = Color(0xFF7C3AED),
  val tertiary: Color = Color(0xFF0EA5E9),
)

data class PlayerUiState(
  val currentTrack: MediaItem? = null,
  val queue: List<MediaItem> = emptyList(),
  val queueIndex: Int = -1,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val shuffle: Boolean = false,
  val repeatMode: RepeatModeState = RepeatModeState.OFF,
  val playingFrom: String = "Listen Now",
  val lyrics: LyricsResponse? = null,
  val lyricsLoading: Boolean = false,
  val palette: AdaptivePalette = AdaptivePalette(),
  val errorMessage: String? = null,
)

class MusicPlayerController(
  private val context: Context,
  private val api: ApiClient,
  private val onTrackStarted: (MediaItem) -> Unit,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val _state = MutableStateFlow(PlayerUiState())
  val state: StateFlow<PlayerUiState> = _state.asStateFlow()

  private var mediaController: MediaController? = null
  private var progressJob: Job? = null
  private var lyricsJob: Job? = null
  private var paletteJob: Job? = null
  private var streamLoadJob: Job? = null

  @Volatile
  private var preferDirectFallback: Boolean = false
  private var currentUsedProxy: Boolean = false
  private var fallbackAttemptedVideoId: String? = null

  fun resetStreamFallback() {
    preferDirectFallback = false
    fallbackAttemptedVideoId = null
  }

  init {
    connectSession()
  }

  private fun connectSession() {
    val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
    val future = MediaController.Builder(context, token).buildAsync()
    future.addListener(
      {
        runCatching {
          val controller = future.get()
          mediaController = controller
          controller.addListener(playerListener)
          startProgressTicker()
        }
      },
      ContextCompat.getMainExecutor(context),
    )
  }

  private val playerListener = object : Player.Listener {
    override fun onIsPlayingChanged(isPlaying: Boolean) {
      _state.update { it.copy(isPlaying = isPlaying) }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
      val buffering = playbackState == Player.STATE_BUFFERING
      val dur = mediaController?.duration?.takeIf { it > 0 } ?: 0L
      _state.update { state ->
        state.copy(
          isBuffering = buffering,
          durationMs = if (dur > 0) dur else state.durationMs,
        )
      }
      if (playbackState == Player.STATE_ENDED) {
        scope.launch { onTrackCompleted() }
      }
    }

    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
      val current = _state.value.currentTrack
      val vid = current?.videoId
      if (currentUsedProxy && !vid.isNullOrBlank() && fallbackAttemptedVideoId != vid) {
        fallbackAttemptedVideoId = vid
        preferDirectFallback = true
        playWithDirectFallback(current, vid)
        return
      }
      _state.update {
        it.copy(
          isPlaying = false,
          isBuffering = false,
          errorMessage = error.localizedMessage ?: "Audio stream failed",
        )
      }
    }
  }

  private fun startProgressTicker() {
    progressJob?.cancel()
    progressJob = scope.launch {
      while (isActive) {
        val controller = mediaController
        if (controller != null && _state.value.currentTrack != null) {
          val pos = controller.currentPosition.coerceAtLeast(0L)
          val dur = controller.duration.takeIf { it > 0 }
            ?: ((_state.value.currentTrack?.durationSeconds ?: 0) * 1000L)
          _state.update { it.copy(positionMs = pos, durationMs = dur) }
        }
        delay(250L)
      }
    }
  }

  fun playTrack(track: MediaItem, queueTracks: List<MediaItem>? = null, sourceLabel: String = "Queue") {
    if (track.videoId.isNullOrBlank()) return
    val playable = queueTracks?.filter { !it.videoId.isNullOrBlank() }.orEmpty()
    val nextQueue: List<MediaItem>
    val nextIdx: Int
    if (playable.isNotEmpty()) {
      val idx = playable.indexOfFirst { it.videoId == track.videoId }
      if (idx >= 0) {
        nextQueue = playable
        nextIdx = idx
      } else {
        nextQueue = listOf(track) + playable
        nextIdx = 0
      }
    } else {
      val curQueue = _state.value.queue
      val existing = curQueue.indexOfFirst { it.videoId == track.videoId }
      if (existing >= 0) {
        nextQueue = curQueue
        nextIdx = existing
      } else {
        nextQueue = listOf(track) + curQueue
        nextIdx = 0
      }
    }

    _state.update {
      it.copy(
        queue = nextQueue,
        queueIndex = nextIdx,
        playingFrom = sourceLabel,
        errorMessage = null,
      )
    }
    loadAndPlay(track)
  }

  fun playQueueIndex(index: Int) {
    val q = _state.value.queue
    if (index !in q.indices) return
    _state.update { it.copy(queueIndex = index, errorMessage = null) }
    loadAndPlay(q[index])
  }

  fun addToQueue(track: MediaItem, playNext: Boolean = false) {
    if (track.videoId.isNullOrBlank()) return
    val currentQueue = _state.value.queue.toMutableList()
    if (currentQueue.isEmpty()) {
      playTrack(track, listOf(track), "Up Next")
      return
    }
    val insertIdx = if (playNext) (_state.value.queueIndex + 1).coerceAtMost(currentQueue.size) else currentQueue.size
    currentQueue.add(insertIdx, track)
    _state.update { it.copy(queue = currentQueue) }
  }

  fun startRadio(track: MediaItem) {
    val videoId = track.videoId ?: return
    scope.launch {
      _state.update { it.copy(isBuffering = true, errorMessage = null) }
      runCatching { api.getWatch(videoId = videoId, radio = true, limit = 25) }
        .onSuccess { watch ->
          val tracks = watch.tracks.filter { !it.videoId.isNullOrBlank() }
          if (tracks.isNotEmpty()) {
            playTrack(tracks.first(), tracks, "Station Radio")
          } else {
            playTrack(track, listOf(track), "Station Radio")
          }
        }
        .onFailure {
          playTrack(track, listOf(track), "Station Radio")
        }
    }
  }

  fun togglePlayPause() {
    val controller = mediaController ?: return
    if (controller.isPlaying) {
      controller.pause()
    } else {
      controller.play()
    }
  }

  fun seekTo(ms: Long) {
    val clamped = ms.coerceAtLeast(0L)
    _state.update { it.copy(positionMs = clamped) }
    mediaController?.seekTo(clamped)
  }

  fun next() {
    scope.launch { advanceTrack(userTriggered = true) }
  }

  fun previous() {
    val st = _state.value
    if (st.currentTrack == null) return
    if (st.positionMs > 3000L) {
      seekTo(0L)
      return
    }
    if (st.queueIndex > 0) {
      playQueueIndex(st.queueIndex - 1)
    } else if (st.queue.isNotEmpty()) {
      playQueueIndex(0)
    }
  }

  fun toggleShuffle() {
    _state.update { it.copy(shuffle = !it.shuffle) }
  }

  fun cycleRepeat() {
    _state.update {
      val next = when (it.repeatMode) {
        RepeatModeState.OFF -> RepeatModeState.ALL
        RepeatModeState.ALL -> RepeatModeState.ONE
        RepeatModeState.ONE -> RepeatModeState.OFF
      }
      it.copy(repeatMode = next)
    }
  }

  fun clearError() {
    _state.update { it.copy(errorMessage = null) }
  }

  private suspend fun onTrackCompleted() {
    advanceTrack(userTriggered = false)
  }

  private suspend fun advanceTrack(userTriggered: Boolean) {
    val st = _state.value
    val q = st.queue
    if (q.isEmpty()) return

    if (!userTriggered && st.repeatMode == RepeatModeState.ONE && st.currentTrack != null) {
      loadAndPlay(st.currentTrack)
      return
    }

    val nextIdx = if (st.shuffle && q.size > 1) {
      val candidates = q.indices.filter { it != st.queueIndex }
      candidates.random()
    } else {
      st.queueIndex + 1
    }

    if (nextIdx in q.indices) {
      playQueueIndex(nextIdx)
      return
    }

    if (st.repeatMode == RepeatModeState.ALL) {
      playQueueIndex(0)
      return
    }

    // Auto-extend queue via YouTube Music radio
    val curId = st.currentTrack?.videoId
    if (!curId.isNullOrBlank()) {
      runCatching { api.getWatch(videoId = curId, radio = true, limit = 15) }
        .onSuccess { watch ->
          val existing = q.mapNotNull { it.videoId }.toSet()
          val fresh = watch.tracks.filter { !it.videoId.isNullOrBlank() && it.videoId !in existing }
          if (fresh.isNotEmpty()) {
            val updated = q + fresh
            _state.update { it.copy(queue = updated, queueIndex = q.size) }
            loadAndPlay(fresh.first())
          }
        }
    }
  }

  private fun buildExoItem(track: MediaItem, videoId: String, streamUri: String): ExoMediaItem {
    val metadata = MediaMetadata.Builder()
      .setTitle(track.title)
      .setArtist(track.displaySubtitle())
      .setAlbumTitle(track.album?.name ?: "YouTube Music")
      .setArtworkUri(track.thumbnail?.let(Uri::parse))
      .build()

    return ExoMediaItem.Builder()
      .setMediaId(videoId)
      .setUri(streamUri)
      .setMediaMetadata(metadata)
      .build()
  }

  private fun startExoMedia(mediaItem: ExoMediaItem, usedProxy: Boolean) {
    currentUsedProxy = usedProxy
    mediaController?.let { controller ->
      controller.setMediaItem(mediaItem)
      controller.prepare()
      controller.play()
    }
  }

  private fun playWithDirectFallback(track: MediaItem, videoId: String) {
    streamLoadJob?.cancel()
    streamLoadJob = scope.launch {
      _state.update { it.copy(isBuffering = true, errorMessage = null) }
      val directUrl = YouTubeStreamResolver.resolveDirectAudioUrl(videoId)
      if (!directUrl.isNullOrBlank()) {
        startExoMedia(buildExoItem(track, videoId, directUrl), usedProxy = false)
      } else {
        startExoMedia(buildExoItem(track, videoId, api.streamUrl(videoId)), usedProxy = false)
      }
    }
  }

  private fun loadAndPlay(track: MediaItem) {
    val videoId = track.videoId ?: return
    val durationGuessMs = (track.durationSeconds ?: 0) * 1000L
    streamLoadJob?.cancel()
    fallbackAttemptedVideoId = null
    _state.update {
      it.copy(
        currentTrack = track,
        isBuffering = true,
        positionMs = 0L,
        durationMs = durationGuessMs,
        lyrics = null,
        errorMessage = null,
      )
    }
    onTrackStarted(track)

    if (preferDirectFallback) {
      playWithDirectFallback(track, videoId)
    } else {
      startExoMedia(buildExoItem(track, videoId, api.streamUrl(videoId)), usedProxy = true)
    }

    fetchLyrics(track, videoId)
    extractAdaptivePalette(track.thumbnail)
  }

  private fun fetchLyrics(track: MediaItem, videoId: String) {
    lyricsJob?.cancel()
    lyricsJob = scope.launch {
      _state.update { it.copy(lyricsLoading = true) }
      runCatching {
        api.getLyrics(
          videoId = videoId,
          title = track.title,
          artist = track.displaySubtitle(),
          durationSeconds = track.durationSeconds,
        )
      }
        .onSuccess { res -> _state.update { it.copy(lyrics = res, lyricsLoading = false) } }
        .onFailure { _state.update { it.copy(lyrics = null, lyricsLoading = false) } }
    }
  }

  private fun extractAdaptivePalette(url: String?) {
    if (url.isNullOrBlank()) return
    paletteJob?.cancel()
    paletteJob = scope.launch(Dispatchers.IO) {
      runCatching {
        val loader = SingletonImageLoader.get(context)
        val req = ImageRequest.Builder(context)
          .data(url)
          .allowHardware(false)
          .build()
        val result = loader.execute(req)
        val bitmap = result.image?.toBitmap() ?: return@runCatching
        val palette = Palette.from(bitmap).generate()
        val c1 = palette.vibrantSwatch?.rgb
          ?: palette.lightVibrantSwatch?.rgb
          ?: palette.dominantSwatch?.rgb
          ?: 0xFFFA2D48.toInt()
        val c2 = palette.darkVibrantSwatch?.rgb
          ?: palette.mutedSwatch?.rgb
          ?: 0xFF7C3AED.toInt()
        val c3 = palette.lightMutedSwatch?.rgb
          ?: palette.darkMutedSwatch?.rgb
          ?: 0xFF0EA5E9.toInt()
        _state.update {
          it.copy(
            palette = AdaptivePalette(
              primary = Color(c1),
              secondary = Color(c2),
              tertiary = Color(c3),
            ),
          )
        }
      }
    }
  }

  fun release() {
    streamLoadJob?.cancel()
    progressJob?.cancel()
    lyricsJob?.cancel()
    paletteJob?.cancel()
    mediaController?.release()
    mediaController = null
  }
}
