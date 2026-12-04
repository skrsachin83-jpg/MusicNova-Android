package com.musicnova.app

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay

class LockScreenLyricsActivity : ComponentActivity() {
    private var controller by mutableStateOf<MediaController?>(null)
    private var controllerFuture: ListenableFuture<MediaController>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true)
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({
            runCatching { controller = controllerFuture?.get() }
        }, MoreExecutors.directExecutor())

        setContent {
            val player = controller
            var title by remember { mutableStateOf("") }
            var artist by remember { mutableStateOf("") }
            var durationMs by remember { mutableLongStateOf(0L) }
            var positionMs by remember { mutableLongStateOf(0L) }
            var lyrics by remember { mutableStateOf<LyricsResult?>(null) }

            LaunchedEffect(player) {
                while (true) {
                    player?.let { active ->
                        title = active.mediaMetadata.title?.toString().orEmpty()
                        artist = active.mediaMetadata.artist?.toString().orEmpty()
                        durationMs = active.duration.takeIf { it > 0L } ?: durationMs
                        positionMs = active.currentPosition.coerceAtLeast(0L)
                    }
                    delay(200L)
                }
            }
            LaunchedEffect(title, artist, durationMs) {
                lyrics = if (title.isBlank() || artist.isBlank() || durationMs <= 0L) null
                else runCatching { LyricsRepository.load(this@LockScreenLyricsActivity, title, artist, durationMs) }
                    .getOrElse { LyricsResult(emptyList()) }
            }
            if (player?.currentMediaItem == null) {
                androidx.compose.material3.Surface(color = MusicNovaColors.Background) {
                    androidx.compose.material3.Text(
                        "No MusicNova track is playing",
                        color = MusicNovaColors.Text,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                SyncedLyricsScreen(title, artist, lyrics, positionMs, MusicNovaColors.Accent) { finish() }
            }
        }
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onDestroy()
    }
}
