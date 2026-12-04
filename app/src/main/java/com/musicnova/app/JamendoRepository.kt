package com.musicnova.app

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object JamendoRepository {
    private const val ENDPOINT = "https://api.jamendo.com/v3.0/tracks/"

    suspend fun search(query: String): List<OnlineTrack> = withContext(Dispatchers.IO) {
        val clientId = BuildConfig.JAMENDO_CLIENT_ID.trim()
        if (clientId.isEmpty() || query.isBlank()) return@withContext emptyList()
        val url = Uri.parse(ENDPOINT).buildUpon()
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("format", "json")
            .appendQueryParameter("limit", "30")
            .appendQueryParameter("search", query)
            .appendQueryParameter("audioformat", "mp32")
            .build().toString()
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "MusicNova-Android/1.0")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) return@withContext emptyList()
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val results = JSONObject(body).optJSONArray("results") ?: return@withContext emptyList()
            buildList {
                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val audio = item.optString("audio").takeIf { it.startsWith("https://") } ?: continue
                    val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(OnlineTrack(
                        id = "jamendo:$id",
                        title = item.optString("name", "Untitled"),
                        artist = item.optString("artist_name", "Independent artist"),
                        durationSeconds = item.optInt("duration", 0),
                        artworkUrl = item.optString("image").takeIf { it.startsWith("https://") },
                        streamUrl = audio,
                        source = "Jamendo"
                    ))
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}
