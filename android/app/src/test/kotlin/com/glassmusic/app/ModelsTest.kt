package com.glassmusic.app

import com.glassmusic.app.data.ArtistRef
import com.glassmusic.app.data.MediaItem
import com.glassmusic.app.data.SearchResponse
import com.glassmusic.app.ui.components.formatDurationMs
import com.glassmusic.app.ui.components.formatDurationSeconds
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ModelsTest {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  @Test
  fun displaySubtitle_formatsArtistsAndArtistRank() {
    val song = MediaItem(
      resultType = "song",
      title = "Instant Crush",
      artists = listOf(ArtistRef("Daft Punk"), ArtistRef("Julian Casablancas")),
    )
    assertEquals("Daft Punk, Julian Casablancas", song.displaySubtitle())

    val artist = MediaItem(
      resultType = "artist",
      title = "Daft Punk",
      rank = "1",
      subscribers = "10.2M",
    )
    assertEquals("#1 · 10.2M subscribers", artist.displaySubtitle())
  }

  @Test
  fun searchResponse_deserializesSafely() {
    val payload = """
      {
        "query": "Daft Punk",
        "results": [
          {
            "resultType": "song",
            "videoId": "khnokW3Mw24",
            "title": "Instant Crush",
            "isExplicit": false,
            "extraIgnoredField": 123
          }
        ]
      }
    """.trimIndent()
    val parsed = json.decodeFromString(SearchResponse.serializer(), payload)
    assertEquals("Daft Punk", parsed.query)
    assertEquals(1, parsed.results.size)
    assertEquals("khnokW3Mw24", parsed.results.first().videoId)
  }

  @Test
  fun formatDurations_rendersTabularMinutesAndSeconds() {
    assertEquals("0:00", formatDurationMs(0L))
    assertEquals("3:27", formatDurationSeconds(207))
    assertEquals("1:05", formatDurationMs(65_000L))
  }
}
