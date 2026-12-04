package com.musicnova.app

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class OnlineTrack(
    val id: String,
    val title: String,
    val artist: String,
    val durationSeconds: Int,
    val artworkUrl: String?,
    val streamUrl: String,
    val source: String = "Audius"
)

object AudiusRepository {
    private const val BASE = "https://api.audius.co/v1"
    private const val APP_NAME = "MusicNova"

    suspend fun trending(): List<OnlineTrack> = requestTracks("/tracks/trending?limit=30")
    suspend fun search(query: String): List<OnlineTrack> =
        requestTracks("/tracks/search?query=${Uri.encode(query)}&limit=30")

    private suspend fun requestTracks(path: String): List<OnlineTrack> = withContext(Dispatchers.IO) {
        val connection = (URL("$BASE$path&app_name=$APP_NAME").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 18000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "MusicNova-Android/1.0")
        }
        try {
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("Audius returned HTTP $code")
            val data = JSONObject(body).optJSONArray("data") ?: return@withContext emptyList()
            buildList {
                for (i in 0 until data.length()) {
                    val item = data.optJSONObject(i) ?: continue
                    if (!item.optBoolean("is_streamable", false) || item.optBoolean("is_stream_gated", false)) continue
                    val id = item.optString("id")
                    if (id.isBlank() || id == "null") continue
                    val user = item.optJSONObject("user")
                    val artwork = item.optJSONObject("artwork")
                    val image = artwork?.optString("150x150")?.takeIf { !it.isNullOrBlank() && it != "null" }
                        ?: artwork?.optString("480x480")?.takeIf { !it.isNullOrBlank() && it != "null" }
                    add(OnlineTrack(
                        id = "audius:$id",
                        title = item.optString("title", "Untitled"),
                        artist = user?.optString("name")?.takeIf { !it.isNullOrBlank() && it != "null" } ?: "Independent artist",
                        durationSeconds = item.optInt("duration", 0),
                        artworkUrl = image,
                        streamUrl = "$BASE/tracks/$id/stream?app_name=$APP_NAME",
                        source = "Audius"
                    ))
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}
