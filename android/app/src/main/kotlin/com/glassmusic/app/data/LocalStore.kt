package com.glassmusic.app.data

import android.content.Context
import kotlinx.serialization.json.Json

class LocalStore(context: Context) {
  private val prefs = context.getSharedPreferences("glass_music_prefs", Context.MODE_PRIVATE)
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  companion object {
    const val DEFAULT_BASE_URL = "https://glassmusic-api.onrender.com"
    private const val KEY_BASE_URL = "backend_base_url"
    private const val KEY_LIBRARY = "local_library_v1"
  }

  fun loadBaseUrl(): String =
    prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL)?.takeIf { it.isNotBlank() } ?: DEFAULT_BASE_URL

  fun saveBaseUrl(url: String) {
    prefs.edit().putString(KEY_BASE_URL, url.trim().trimEnd('/')).apply()
  }

  fun loadSnapshot(): LocalStoreSnapshot {
    val raw = prefs.getString(KEY_LIBRARY, null) ?: return LocalStoreSnapshot()
    return runCatching {
      json.decodeFromString(LocalStoreSnapshot.serializer(), raw)
    }.getOrDefault(LocalStoreSnapshot())
  }

  fun saveSnapshot(snapshot: LocalStoreSnapshot) {
    val encoded = json.encodeToString(LocalStoreSnapshot.serializer(), snapshot)
    prefs.edit().putString(KEY_LIBRARY, encoded).apply()
  }
}
