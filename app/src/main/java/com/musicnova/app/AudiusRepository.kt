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

data class CatalogPage(
    val tracks: List<OnlineTrack>,
    val nextOffset: Int,
    val hasMore: Boolean
)

object AudiusRepository {
    private const val BASE = "https://api.audius.co/v1"
    private const val APP_NAME = "MusicNova"
    const val PAGE_SIZE = 50

    suspend fun trending(offset: Int = 0): CatalogPage =
        requestTracks("/tracks/trending", offset)

    suspend fun search(query: String, offset: Int = 0): CatalogPage =
        requestTracks("/tracks/search?query=${Uri.encode(query)}", offset)

    fun streamUrl(trackId: String): String =
        "$BASE/tracks/${Uri.encode(trackId)}/stream?app_name=$APP_NAME"

    private suspend fun requestTracks(path: String, offset: Int): CatalogPage = withContext(Dispatchers.IO) {
        val url = Uri.parse("$BASE$path").buildUpon()
            .appendQueryParameter("limit", PAGE_SIZE.toString())
            .appendQueryParameter("offset", offset.toString())
            .appendQueryParameter("app_name", APP_NAME)
            .build().toString()
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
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
            val data = JSONObject(body).optJSONArray("data") ?: return@withContext CatalogPage(emptyList(), offset, false)
            val rawCount = data.length()
            val tracks = buildList {
                for (i in 0 until rawCount) {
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
            CatalogPage(tracks, offset + rawCount, rawCount == PAGE_SIZE)
        } finally {
            connection.disconnect()
        }
    }
}
