package com.musicnova.app

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lyricLines: List<LyricLine> = emptyList()
    private var lyricsTrackId: String? = null
    private var activeTrackId: String? = null
    private var trackLoadJob: Job? = null
    private val retryAttempted = mutableSetOf<String>()
    private var consecutiveFailures = 0

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        mediaSession = MediaSession.Builder(this, player).build()
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
                    retryAttempted.clear()
                    consecutiveFailures = 0
                }
                publishCurrentTrack()
            }
            override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) = publishCurrentTrack()

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                val failedItem = player.currentMediaItem ?: return
                val mediaId = failedItem.mediaId
                serviceScope.launch {
                    if (retryAttempted.add(mediaId)) {
                        val refreshedUri = runCatching {
                            when {
                                mediaId.startsWith("audius:") -> AudiusRepository.streamUrl(mediaId.removePrefix("audius:"))
                                mediaId.startsWith("jamendo:") -> JamendoRepository.streamUrl(mediaId.removePrefix("jamendo:"))
                                else -> null
                            }
                        }.getOrNull()
                        if (!refreshedUri.isNullOrBlank() && player.currentMediaItem?.mediaId == mediaId) {
                            val index = player.currentMediaItemIndex
                            player.replaceMediaItem(index, failedItem.buildUpon().setUri(refreshedUri).build())
                            player.seekToDefaultPosition(index)
                            player.prepare()
                            player.play()
                            return@launch
                        }
                    }
                    consecutiveFailures += 1
                    val failureLimit = player.mediaItemCount.coerceAtLeast(1).coerceAtMost(3)
                    if (consecutiveFailures >= failureLimit || !player.hasNextMediaItem()) {
                        player.pause()
                    } else {
                        player.seekToNextMediaItem()
                        player.prepare()
                        player.play()
                    }
                }
            }
        })
        serviceScope.launch {
            while (isActive) {
                publishCurrentTrack()
                val currentId = player.currentMediaItem?.mediaId
                if (currentId != null && currentId == lyricsTrackId && lyricLines.isNotEmpty()) {
                    val index = lyricLines.indexOfLast { it.timeMs <= player.currentPosition.coerceAtLeast(0L) }
                    WallpaperPlaybackState.publishLyric(lyricLines.getOrNull(index)?.text)
                }
                delay(250L)
            }
        }
    }

    private fun publishCurrentTrack() {
        val item = player.currentMediaItem ?: return // Keep the last artwork/theme while idle.
        val metadata = player.mediaMetadata
        val id = item.mediaId.ifBlank { metadata.title?.toString().orEmpty() }
        val title = metadata.title?.toString().orEmpty()
        val artist = metadata.artist?.toString().orEmpty()
        val artwork = metadata.artworkUri?.toString()
        if (id != activeTrackId) {
            activeTrackId = id
            lyricsTrackId = null
            lyricLines = emptyList()
            WallpaperPlaybackState.publishLyric(null)
            trackLoadJob?.cancel()
            trackLoadJob = serviceScope.launch {
                repeat(20) {
                    if (player.currentMediaItem?.mediaId != id) return@launch
                    val duration = player.duration
                    if (duration > 0L && title.isNotBlank()) {
                        lyricLines = runCatching {
                            LyricsRepository.load(applicationContext, title, artist, duration)
                        }.getOrNull()?.lines.orEmpty()
                        lyricsTrackId = id
                        return@launch
                    }
                    delay(300L)
                }
                lyricsTrackId = id
            }
            serviceScope.launch {
                val palette = loadArtworkPalette(artwork)
                if (player.currentMediaItem?.mediaId == id) {
                    WallpaperPlaybackState.publishTrack(
                        artworkUrl = artwork,
                        dominantColor = palette.dominant,
                        vibrantColor = palette.vibrant,
                        mutedColor = palette.muted,
                        title = title,
                        artist = artist
                    )
                }
            }
        }
    }

    private suspend fun loadArtworkPalette(uri: String?): IntPalette = withContext(Dispatchers.IO) {
        if (uri.isNullOrBlank()) return@withContext IntPalette.Default
        var connection: HttpURLConnection? = null
        try {
            val parsed = Uri.parse(uri)
            val bitmap = if (parsed.scheme == "content" || parsed.scheme == "file") {
                applicationContext.contentResolver.openInputStream(parsed)?.use { input ->
                    BitmapFactory.decodeStream(input, null, BitmapFactory.Options().apply { inSampleSize = 4 })
                }
            } else {
                connection = (URL(uri).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 10000
                    instanceFollowRedirects = true
                }
                connection.inputStream.use { input ->
                    BitmapFactory.decodeStream(input, null, BitmapFactory.Options().apply { inSampleSize = 4 })
                }
            } ?: return@withContext IntPalette.Default
            try {
                val palette = AlbumPalette.from(bitmap)
                IntPalette(palette.dominant.value.toInt(), palette.vibrant.value.toInt(), palette.muted.value.toInt())
            } finally {
                bitmap.recycle()
            }
        } catch (_: Exception) {
            IntPalette.Default
        } finally {
            connection?.disconnect()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        trackLoadJob?.cancel()
        serviceScope.cancel()
        mediaSession?.run { player.release(); release() }
        mediaSession = null
        super.onDestroy()
    }
}

private data class IntPalette(val dominant: Int, val vibrant: Int, val muted: Int) {
    companion object {
        val Default = IntPalette(0xFF171522.toInt(), 0xFF8065B5.toInt(), 0xFF393044.toInt())
    }
}
