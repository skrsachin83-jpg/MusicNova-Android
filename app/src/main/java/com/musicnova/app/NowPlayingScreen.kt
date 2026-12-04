package com.musicnova.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

@Composable
fun NowPlayingScreen(
    title: String,
    artist: String,
    artworkUrl: String?,
    palette: AlbumPalette,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isLiked: Boolean,
    shuffleEnabled: Boolean,
    repeatEnabled: Boolean,
    lyrics: LyricsResult?,
    onLike: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    onLyrics: () -> Unit,
    onBack: () -> Unit,
    companionMode: Boolean = false,
    onLockScreenLyrics: (() -> Unit)? = null,
    onQueue: () -> Unit = {},
    playbackLoading: Boolean = false,
    playbackError: String? = null,
    onRetry: () -> Unit = {}
) {
    val accent = palette.vibrant
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.dominant.copy(alpha = .62f), MusicNovaColors.Background, MusicNovaColors.Background)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.ArrowBack, "Back", tint = MusicNovaColors.Text)
            }
            Text(if (companionMode) "COMPANION MODE" else "NOW PLAYING", color = MusicNovaColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .shadow(38.dp, RoundedCornerShape(28.dp), ambientColor = accent.copy(alpha = .48f), spotColor = palette.muted.copy(alpha = .34f))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(palette.muted, palette.dominant, accent.copy(alpha = .78f)))),
            contentAlignment = Alignment.Center
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = "Album cover",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text("♫", color = MusicNovaColors.Text, fontSize = 112.sp, fontWeight = FontWeight.Light)
            }
        }
        Spacer(Modifier.height(30.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = MusicNovaColors.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = SpaceGrotesk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(artist, color = MusicNovaColors.SecondaryText, fontSize = 15.sp, fontFamily = Inter, modifier = Modifier.padding(top = 5.dp))
            }
            if (!companionMode) IconButton(onClick = onLike) {
                Icon(if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Like", tint = if (isLiked) accent else MusicNovaColors.SecondaryText)
            }
        }
        if (playbackLoading && !companionMode) androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), color = accent, trackColor = MusicNovaColors.Surface)
        if (playbackError != null && !companionMode) {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(playbackError, color = MusicNovaColors.SecondaryText, fontSize = 12.sp)
                androidx.compose.material3.TextButton(onClick = onRetry) { Text("Retry", color = accent) }
            }
        }
        if (companionMode) {
            androidx.compose.material3.LinearProgressIndicator(
                progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), color = accent, trackColor = MusicNovaColors.Surface
            )
        } else Slider(
            value = if (durationMs > 0) positionMs.toFloat().coerceIn(0f, durationMs.toFloat()) else 0f,
            onValueChange = { onSeek(it.toLong()) },
            valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = MusicNovaColors.Surface)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(positionMs), color = MusicNovaColors.SecondaryText, fontSize = 12.sp)
            Text(formatDuration(durationMs), color = MusicNovaColors.SecondaryText, fontSize = 12.sp)
        }
        if (!companionMode) Row(
            Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onShuffle) { Icon(Icons.Default.Shuffle, "Shuffle", tint = if (shuffleEnabled) accent else MusicNovaColors.SecondaryText) }
            IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, "Previous", tint = MusicNovaColors.Text, modifier = Modifier.size(34.dp)) }
            IconButton(
                onClick = onPlayPause,
                modifier = Modifier.size(76.dp).clip(CircleShape).background(accent)
            ) {
                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play or pause", tint = MusicNovaColors.Background, modifier = Modifier.size(42.dp))
            }
            IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, "Next", tint = MusicNovaColors.Text, modifier = Modifier.size(34.dp)) }
            IconButton(onClick = onRepeat) { Icon(Icons.Default.Repeat, "Repeat", tint = if (repeatEnabled) accent else MusicNovaColors.SecondaryText) }
            IconButton(onClick = onQueue) { Icon(Icons.Default.PlaylistPlay, "Up next", tint = MusicNovaColors.SecondaryText) }
        }
        LyricsPreviewCard(lyrics, positionMs, accent, onLyrics)
        if (companionMode && onLockScreenLyrics != null) {
            androidx.compose.material3.TextButton(onClick = onLockScreenLyrics, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Open lock-screen lyrics", color = accent)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(if (companionMode) "Lyrics and theme only • Audio stays in the other app" else "Streaming online • MusicNova", color = MusicNovaColors.SecondaryText, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 24.dp))
    }
}

fun formatDuration(milliseconds: Long): String {
    val seconds = (milliseconds / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
