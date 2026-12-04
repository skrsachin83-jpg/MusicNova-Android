package com.musicnova.app

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object JamendoRepository {
    private const val ENDPOINT = "https://api.jamendo.com/v3.0"
    const val PAGE_SIZE = 100

    suspend fun trending(offset: Int = 0): CatalogPage =
        requestTracks("/charts/track/", null, offset)

    suspend fun search(query: String, offset: Int = 0): CatalogPage {
        if (query.isBlank()) return trending(offset)
        return requestTracks("/tracks/", query, offset)
    }

    suspend fun resolveStream(trackId: String): String = withContext(Dispatchers.IO) {
        val clientId = BuildConfig.JAMENDO_CLIENT_ID.trim()
        require(clientId.isNotEmpty()) { "Jamendo client ID is not configured" }
        val uri = Uri.parse("$ENDPOINT/tracks/").buildUpon()
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("format", "json")
            .appendQueryParameter("id", trackId)
            .appendQueryParameter("audioformat", "mp32")
            .build().toString()
        val connection = (URL(uri).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("User-Agent", "MusicNova-Android/1.0")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Jamendo returned HTTP $code")
            val results = JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).optJSONArray("results")
            results?.optJSONObject(0)?.optString("audio")?.takeIf { it.startsWith("https://") }
                ?: throw IllegalStateException("Jamendo stream is unavailable")
        } finally { connection.disconnect() }
    }

    private suspend fun requestTracks(path: String, query: String?, offset: Int): CatalogPage = withContext(Dispatchers.IO) {
        val clientId = BuildConfig.JAMENDO_CLIENT_ID.trim()
        if (clientId.isEmpty()) return@withContext CatalogPage(emptyList(), offset, false)
        val builder = Uri.parse("$ENDPOINT$path").buildUpon()
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("format", "json")
            .appendQueryParameter("limit", PAGE_SIZE.toString())
            .appendQueryParameter("offset", offset.toString())
            .appendQueryParameter("audioformat", "mp32")
        if (!query.isNullOrBlank()) builder.appendQueryParameter("search", query)
        val connection = (URL(builder.build().toString()).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "MusicNova-Android/1.0")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Jamendo returned HTTP $code")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val results = JSONObject(body).optJSONArray("results") ?: return@withContext CatalogPage(emptyList(), offset, false)
            val rawCount = results.length()
            val tracks = buildList {
                for (i in 0 until rawCount) {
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
            CatalogPage(tracks, offset + rawCount, rawCount == PAGE_SIZE)
        } finally {
            connection.disconnect()
        }
    }
}
