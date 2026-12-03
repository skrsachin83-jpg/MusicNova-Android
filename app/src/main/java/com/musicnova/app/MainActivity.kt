package com.musicnova.app

import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import com.google.common.util.concurrent.ListenableFuture

private val Ivory = Color(0xFFFFFBF4)
private val Gold = Color(0xFFC18A2B)
private val Ink = Color(0xFF211D18)
private val Muted = Color(0xFF82796D)

class MainActivity : ComponentActivity() {
    private var controller by mutableStateOf<MediaController?>(null)
    private var controllerFuture: ListenableFuture<MediaController>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({
            runCatching { controller = controllerFuture?.get() }
        }, MoreExecutors.directExecutor())
        setContent { MusicNovaApp(controller) }
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onDestroy()
    }
}

@Composable
private fun MusicNovaApp(player: MediaController?) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var fullPlayer by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("Choose music") }
    var artist by remember { mutableStateOf("Your personal library") }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    var queueTitles by remember { mutableStateOf(emptyList<String>()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val items = uris.mapIndexed { index, uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val displayName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
                    ?.replace('_', ' ')?.ifBlank { null } ?: "Local track ${index + 1}"
                MediaItem.Builder()
                    .setUri(uri)
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(displayName).setArtist("On this device").build())
                    .build()
            }
            runCatching {
                player?.setMediaItems(items, 0, 0L)
                player?.prepare()
                player?.play()
                queueTitles = items.mapIndexed { i, item -> item.mediaMetadata.title?.toString() ?: "Track ${i + 1}" }
                fullPlayer = true
            }
        }
    }

    LaunchedEffect(player) {
        while (true) {
            player?.let { p ->
                position = p.currentPosition.coerceAtLeast(0)
                duration = p.duration.takeIf { it > 0 } ?: 0
                playing = p.isPlaying
                p.mediaMetadata.title?.toString()?.takeIf(String::isNotBlank)?.let { title = it }
                p.mediaMetadata.artist?.toString()?.takeIf(String::isNotBlank)?.let { artist = it }
            }
            delay(350)
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(
        primary = Gold, secondary = Gold, background = Ivory, surface = Color.White,
        onBackground = Ink, onSurface = Ink
    )) {
        Surface(Modifier.fillMaxSize(), color = Ivory) {
            if (fullPlayer) {
                FullPlayer(
                    title = title, artist = artist, position = position, duration = duration,
                    playing = playing, queueTitles = queueTitles,
                    onBack = { fullPlayer = false },
                    onPlay = { if (playing) player?.pause() else player?.play() },
                    onSeek = { player?.seekTo(it) },
                    onPick = { picker.launch(arrayOf("audio/mpeg", "audio/*")) },
                    onPrevious = { player?.seekToPreviousMediaItem() },
                    onNext = { player?.seekToNextMediaItem() },
                    onShuffle = { player?.shuffleModeEnabled = !(player?.shuffleModeEnabled ?: false) },
                    onRepeat = {
                        player?.repeatMode = when (player?.repeatMode) {
                            androidx.media3.common.Player.REPEAT_MODE_OFF -> androidx.media3.common.Player.REPEAT_MODE_ALL
                            androidx.media3.common.Player.REPEAT_MODE_ALL -> androidx.media3.common.Player.REPEAT_MODE_ONE
                            else -> androidx.media3.common.Player.REPEAT_MODE_OFF
                        }
                    }
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("♫", color = Gold, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text("Music", fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text("Nova", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Gold)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.Headphones, contentDescription = "Music")
                    }
                    OutlinedButton(
                        onClick = { picker.launch(arrayOf("audio/mpeg", "audio/*")) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add MP3 / audio files")
                    }
                    Text("Feel the Music", Modifier.padding(start = 22.dp, top = 24.dp), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("A beautiful home for your sound.", Modifier.padding(start = 22.dp, top = 4.dp), color = Muted)
                    Row(
                        Modifier.padding(20.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF33291D), Color(0xFFD1A34E))))
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("MUSIC, REFINED", color = Color.White.copy(alpha = .75f), fontSize = 12.sp, letterSpacing = 1.5.sp)
                            Text("Premium sound,\nbeautifully simple.", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("Select multiple tracks to build a queue", color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
                        }
                        Icon(Icons.Default.GraphicEq, null, tint = Color.White, modifier = Modifier.size(62.dp))
                    }
                    Text("Your queue", Modifier.padding(horizontal = 22.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    if (queueTitles.isEmpty()) {
                        Text("Your selected songs will appear here.", Modifier.padding(horizontal = 22.dp, vertical = 12.dp), color = Muted)
                    } else {
                        LazyColumn(Modifier.weight(1f)) {
                            itemsIndexed(queueTitles) { index, name ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { player?.seekTo(index, 0L); player?.play(); fullPlayer = true }
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AlbumTile(Modifier.size(48.dp))
                                    Text(name, Modifier.weight(1f).padding(start = 14.dp), fontWeight = FontWeight.Medium, maxLines = 1)
                                    if (player?.currentMediaItemIndex == index) Icon(Icons.Default.Equalizer, null, tint = Gold)
                                }
                            }
                        }
                    }
                    if (player?.currentMediaItem != null) {
                        Row(
                            Modifier.fillMaxWidth().clickable { fullPlayer = true }.background(Color.White).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AlbumTile(Modifier.size(44.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(artist, color = Muted, fontSize = 12.sp)
                            }
                            IconButton(onClick = { if (playing) player.pause() else player.play() }) {
                                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Gold)
                            }
                        }
                    }
                    NavigationBar(containerColor = Color.White) {
                        listOf("Home", "Search", "Library", "Profile").forEachIndexed { i, label ->
                            NavigationBarItem(
                                selected = selectedTab == i, onClick = { selectedTab = i },
                                icon = { Icon(listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic, Icons.Default.Person)[i], null) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumTile(modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3C3024), Color(0xFFE2BC73)))),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Default.Album, null, tint = Color.White, modifier = Modifier.fillMaxSize(.48f))
    }
}

@Composable
private fun FullPlayer(
    title: String, artist: String, position: Long, duration: Long, playing: Boolean,
    queueTitles: List<String>, onBack: () -> Unit, onPlay: () -> Unit, onSeek: (Long) -> Unit,
    onPick: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit,
    onShuffle: () -> Unit, onRepeat: () -> Unit
) {
    var showLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    val transition = rememberInfiniteTransition(label = "gold-wave")
    val wave by transition.animateFloat(.25f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "wave")
    Column(Modifier.fillMaxSize().background(Ivory).padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.KeyboardArrowDown, null) }
            Text(if (showLyrics) "LIVE LYRICS" else if (showQueue) "PLAY QUEUE" else "NOW PLAYING", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
            IconButton(onClick = onPick) { Icon(Icons.Default.Add, "Add songs") }
        }
        when {
            showQueue -> {
                LazyColumn(Modifier.weight(1f)) {
                    itemsIndexed(queueTitles) { i, name ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            AlbumTile(Modifier.size(46.dp))
                            Text(name, Modifier.weight(1f).padding(start = 12.dp), maxLines = 1)
                            Text("${i + 1}", color = Muted)
                        }
                    }
                }
                OutlinedButton(onClick = { showQueue = false }, modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) { Text("Back to Player") }
            }
            showLyrics -> {
                Spacer(Modifier.height(22.dp))
                Text("♪  $title", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(artist, color = Muted)
                Spacer(Modifier.height(40.dp))
                Text("Synced lyrics need a matching timestamped .LRC file. No lyrics are fabricated.", color = Muted, fontSize = 14.sp)
                Spacer(Modifier.height(18.dp))
                Text("Live Lyrics", color = Gold, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = { showLyrics = false }, modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) { Text("Back to Player") }
            }
            else -> {
                Box(
                    Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF3D3021), Color(0xFFD9B66E), Color(0xFF8E6424)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Album, null, tint = Color.White.copy(alpha = .85f), modifier = Modifier.fillMaxSize(.42f))
                    Canvas(Modifier.fillMaxSize()) {
                        repeat(24) { i ->
                            val h = size.height * .025f * (.4f + wave * ((i % 5) + 1) / 6f)
                            drawLine(Color.White.copy(alpha = .35f), Offset(size.width * i / 24f, size.height * .9f), Offset(size.width * i / 24f, size.height * .9f - h), strokeWidth = 3f)
                        }
                    }
                }
                Text(title, fontSize = 25.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(artist, color = Muted, fontSize = 16.sp)
                Slider(
                    value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
                    onValueChange = { onSeek(it.toLong()) },
                    valueRange = 0f..duration.coerceAtLeast(1).toFloat(),
                    colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(time(position), color = Muted, fontSize = 12.sp)
                    Text(time(duration), color = Muted, fontSize = 12.sp)
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onShuffle) { Icon(Icons.Default.Shuffle, null, tint = Gold) }
                    IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, null, modifier = Modifier.size(34.dp)) }
                    IconButton(onClick = onPlay, modifier = Modifier.size(76.dp).background(Gold, CircleShape)) {
                        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                    IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, null, modifier = Modifier.size(34.dp)) }
                    IconButton(onClick = onRepeat) { Icon(Icons.Default.Repeat, null, tint = Gold) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { showLyrics = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp)) {
                        Icon(Icons.Default.GraphicEq, null); Spacer(Modifier.width(6.dp)); Text("Live Lyrics")
                    }
                    OutlinedButton(onClick = { showQueue = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp)) {
                        Icon(Icons.Default.QueueMusic, null); Spacer(Modifier.width(6.dp)); Text("Queue")
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun time(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
