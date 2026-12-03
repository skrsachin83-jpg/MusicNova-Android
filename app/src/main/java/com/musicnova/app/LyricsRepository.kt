package com.musicnova.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LyricLine(val timeMs: Long, val text: String)
data class LyricsResult(val lines: List<LyricLine>, val source: String = "LRCLIB", val available: Boolean = lines.isNotEmpty(), val isSynced: Boolean = lines.isNotEmpty())

object LyricsRepository {
    private const val BASE = "https://lrclib.net/api/get"

    suspend fun load(context: Context, title: String, artist: String, durationMs: Long): LyricsResult =
        withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "synced_lyrics").apply { mkdirs() }
            val cacheFile = File(cacheDir, "${safe(title)}_${safe(artist)}_${durationMs / 1000}.json")
            if (cacheFile.exists() && System.currentTimeMillis() - cacheFile.lastModified() < 7L * 24 * 60 * 60 * 1000) {
                parseResponse(cacheFile.readText())
            } else {
                val query = listOf(
                    "track_name" to title,
                    "artist_name" to artist,
                    "duration" to (durationMs / 1000L).toString()
                ).joinToString("&") { (key, value) -> "$key=${encode(value)}" }
                val connection = (URL("$BASE?$query").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10000
                    readTimeout = 15000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "MusicNova-Android/1.0 (lyrics lookup)")
                }
                try {
                    val code = connection.responseCode
                    if (code == HttpURLConnection.HTTP_NOT_FOUND) return@withContext LyricsResult(emptyList())
                    if (code !in 200..299) return@withContext LyricsResult(emptyList())
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    cacheFile.writeText(body)
                    parseResponse(body)
                } finally {
                    connection.disconnect()
                }
            }
        }

    private fun parseResponse(json: String): LyricsResult {
        val obj = JSONObject(json)
        val synced = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        val plain = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        val parsed = synced?.let(::parseLrc).orEmpty()
        if (parsed.isNotEmpty()) return LyricsResult(parsed, isSynced = true)
        val fallback = plain.orEmpty().lineSequence().mapIndexed { index, line ->
            LyricLine(index * 5000L, line.trim())
        }.filter { it.text.isNotBlank() }.toList()
        return LyricsResult(fallback, isSynced = false)
    }

    fun parseLrc(raw: String): List<LyricLine> {
        val timestamp = Regex("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?]")
        return raw.lineSequence().flatMap { line ->
            val matches = timestamp.findAll(line).toList()
            if (matches.isEmpty()) emptySequence()
            else {
                val text = line.substringAfterLast("]").trim()
                matches.asSequence().map { match ->
                    val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                    val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                    val fraction = match.groupValues[3]
                    val millis = when (fraction.length) {
                        1 -> (fraction.toLongOrNull() ?: 0L) * 100L
                        2 -> (fraction.toLongOrNull() ?: 0L) * 10L
                        3 -> fraction.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    LyricLine((minutes * 60 + seconds) * 1000 + millis, text)
                }
            }
        }.filter { it.text.isNotBlank() }.sortedBy { it.timeMs }.toList()
    }

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())
    private fun safe(value: String): String = value.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(50)
}
