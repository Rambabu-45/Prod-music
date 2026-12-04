package com.glassmusic.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.ui.components.FloatingMiniPlayer
import com.glassmusic.app.ui.theme.GlassMusicTheme
import dev.chrisbanes.haze.rememberHazeState
import org.junit.Rule
import org.junit.Test

class GlassComponentsTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun miniPlayer_rendersTrackTitle() {
    composeTestRule.setContent {
      GlassMusicTheme {
        val hazeState = rememberHazeState()
        FloatingMiniPlayer(
          hazeState = hazeState,
          track = MediaItem(title = "Blinding Lights", subtitle = "The Weeknd", videoId = "demo"),
          isPlaying = false,
          isBuffering = false,
          progress = 0.5f,
          onTap = {},
          onTogglePlay = {},
          onNext = {},
        )
      }
    }
    composeTestRule.onNodeWithText("Blinding Lights").assertExists()
  }
}
