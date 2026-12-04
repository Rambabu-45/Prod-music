package com.glassmusic.app.player

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

private data class InnerTubeClientSpec(
  val userAgent: String,
  val clientNameHeader: String,
  val clientVersionHeader: String,
  val clientBody: JsonObject,
)

/**
 * Resolves a direct byte-range playable audio stream on the device when the
 * cloud proxy backend is rate-limited by YouTube from a datacenter IP.
 */
object YouTubeStreamResolver {
  private val json = Json { ignoreUnknownKeys = true; isLenient = true }
  private val jsonType = "application/json; charset=utf-8".toMediaType()
  private val visitorRegex = Regex("\"VISITOR_DATA\":\"([^\"]+)\"")

  private val http = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .build()

  @Volatile
  private var cachedVisitorData: String? = null

  private val clients = listOf(
    InnerTubeClientSpec(
      userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
      clientNameHeader = "5",
      clientVersionHeader = "20.10.4",
      clientBody = buildJsonObject {
        put("clientName", "IOS")
        put("clientVersion", "20.10.4")
        put("deviceMake", "Apple")
        put("deviceModel", "iPhone16,2")
        put("osName", "iPhone")
        put("osVersion", "18.3.2.22D82")
        put("hl", "en")
        put("gl", "US")
      },
    ),
    InnerTubeClientSpec(
      userAgent = "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
      clientNameHeader = "28",
      clientVersionHeader = "1.65.10",
      clientBody = buildJsonObject {
        put("clientName", "ANDROID_VR")
        put("clientVersion", "1.65.10")
        put("deviceMake", "Oculus")
        put("deviceModel", "Quest 3")
        put("androidSdkVersion", 32)
        put("osName", "Android")
        put("osVersion", "12L")
        put("hl", "en")
        put("gl", "US")
      },
    ),
  )

  suspend fun resolveDirectAudioUrl(videoId: String): String? = withContext(Dispatchers.IO) {
    val visitorData = cachedVisitorData ?: fetchVisitorData(videoId)?.also { cachedVisitorData = it }

    for (spec in clients) {
      val payload = buildJsonObject {
        put("videoId", videoId)
        put("context", buildJsonObject { put("client", spec.clientBody) })
      }.toString()

      val reqBuilder = Request.Builder()
        .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
        .header("User-Agent", spec.userAgent)
        .header("X-YouTube-Client-Name", spec.clientNameHeader)
        .header("X-YouTube-Client-Version", spec.clientVersionHeader)
        .header("Cookie", "SOCS=CAI")
        .post(payload.toRequestBody(jsonType))
      if (!visitorData.isNullOrBlank()) {
        reqBuilder.header("X-Goog-Visitor-Id", visitorData)
      }

      val resolved = runCatching {
        http.newCall(reqBuilder.build()).execute().use { resp ->
          if (!resp.isSuccessful) return@use null
          val body = resp.body.string()
          val root = json.parseToJsonElement(body).jsonObject
          val formats = root["streamingData"]
            ?.jsonObject?.get("adaptiveFormats")
            ?.jsonArray ?: return@use null

          formats.asSequence()
            .mapNotNull { it as? JsonObject }
            .mapNotNull { fmt ->
              val mime = fmt["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty()
              val url = fmt["url"]?.jsonPrimitive?.contentOrNull
              val bitrate = fmt["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
              if (mime.startsWith("audio/") && !url.isNullOrBlank()) {
                Triple(url, mime, bitrate)
              } else {
                null
              }
            }
            .sortedWith(
              compareByDescending<Triple<String, String, Int>> {
                it.second.lowercase().contains("audio/mp4")
              }.thenByDescending { it.third },
            )
            .firstOrNull()?.first
        }
      }.getOrNull()

      if (!resolved.isNullOrBlank()) {
        return@withContext resolved
      }
    }
    null
  }

  private fun fetchVisitorData(videoId: String): String? = runCatching {
    val req = Request.Builder()
      .url("https://www.youtube.com/watch?v=$videoId")
      .header(
        "User-Agent",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/128.0.0.0 Safari/537.36",
      )
      .header("Cookie", "SOCS=CAI")
      .get()
      .build()
    http.newCall(req).execute().use { resp ->
      val html = resp.body.string()
      visitorRegex.find(html)?.groupValues?.getOrNull(1)
    }
  }.getOrNull()
}
