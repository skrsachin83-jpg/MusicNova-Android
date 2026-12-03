package com.musicnova.app

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
        controllerFuture?.addListener({ runCatching { controller = controllerFuture?.get() } }, MoreExecutors.directExecutor())
        setContent { MusicNovaApp(controller) }
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onDestroy()
    }
}

@Composable
private fun Artwork(url: String?, modifier: Modifier = Modifier, iconSize: androidx.compose.ui.unit.Dp = 32.dp) {
    Box(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3C3024), Color(0xFFE2BC73)))),
        contentAlignment = Alignment.Center
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = "Album artwork",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(Icons.Default.MusicNote, null, tint = Color.White, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
private fun MusicNovaApp(player: MediaController?) {
    var tracks by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("For You") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var fullPlayer by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("MusicNova") }
    var artist by remember { mutableStateOf("Discover independent music") }
    var artworkUrl by remember { mutableStateOf<String?>(null) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun loadMusic(search: String? = null) {
        scope.launch {
            loading = true
            error = null
            try {
                tracks = if (search.isNullOrBlank()) AudiusRepository.trending() else AudiusRepository.search(search)
                if (tracks.isEmpty()) error = "No playable tracks found. Try another search."
            } catch (e: Exception) {
                error = "Music catalog is temporarily unavailable. Check your internet and try again."
            } finally {
                loading = false
            }
        }
    }

    fun playTrack(index: Int) {
        val selected = tracks.getOrNull(index) ?: return
        val items = tracks.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(track.streamUrl)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setArtworkUri(track.artworkUrl?.let(Uri::parse))
                        .build()
                )
                .build()
        }
        player?.setMediaItems(items, index, 0L)
        player?.prepare()
        player?.play()
        title = selected.title
        artist = selected.artist
        artworkUrl = selected.artworkUrl
        fullPlayer = true
    }

    LaunchedEffect(Unit) { loadMusic() }
    LaunchedEffect(player) {
        while (true) {
            player?.let { p ->
                position = p.currentPosition.coerceAtLeast(0)
                duration = p.duration.takeIf { it > 0 } ?: 0
                playing = p.isPlaying
                p.mediaMetadata.title?.toString()?.takeIf(String::isNotBlank)?.let { title = it }
                p.mediaMetadata.artist?.toString()?.takeIf(String::isNotBlank)?.let { artist = it }
                p.mediaMetadata.artworkUri?.toString()?.let { artworkUrl = it }
            }
            delay(400)
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(
        primary = Gold, secondary = Gold, background = Ivory, surface = Color.White,
        onBackground = Ink, onSurface = Ink
    )) {
        Surface(Modifier.fillMaxSize(), color = Ivory) {
            if (fullPlayer) {
                Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
                    Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { fullPlayer = false }) { Icon(Icons.Default.KeyboardArrowDown, "Back") }
                        Text("NOW PLAYING", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
                        Icon(Icons.Default.Wifi, contentDescription = "Online streaming", tint = Gold)
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(30.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF33291D), Color(0xFFD1A34E), Color(0xFF8E6424)))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!artworkUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = artworkUrl,
                                contentDescription = "Album artwork",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Default.Album, null, tint = Color.White, modifier = Modifier.size(112.dp))
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    Text(title, fontSize = 25.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(artist, color = Muted, fontSize = 16.sp)
                    Slider(
                        value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
                        onValueChange = { player?.seekTo(it.toLong()) },
                        valueRange = 0f..duration.coerceAtLeast(1).toFloat(),
                        colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(time(position), color = Muted, fontSize = 12.sp)
                        Text(time(duration), color = Muted, fontSize = 12.sp)
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { player?.shuffleModeEnabled = !(player?.shuffleModeEnabled ?: false) }) { Icon(Icons.Default.Shuffle, null, tint = Gold) }
                        IconButton(onClick = { player?.seekToPreviousMediaItem() }) { Icon(Icons.Default.SkipPrevious, null, modifier = Modifier.size(36.dp)) }
                        IconButton(onClick = { if (playing) player?.pause() else player?.play() }, modifier = Modifier.size(76.dp).background(Gold, CircleShape)) {
                            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(42.dp))
                        }
                        IconButton(onClick = { player?.seekToNextMediaItem() }) { Icon(Icons.Default.SkipNext, null, modifier = Modifier.size(36.dp)) }
                        IconButton(onClick = { player?.repeatMode = if (player?.repeatMode == 0) 2 else 0 }) { Icon(Icons.Default.Repeat, null, tint = Gold) }
                    }
                    Text("Streaming online • No phone MP3 required", Modifier.align(Alignment.CenterHorizontally).padding(bottom = 28.dp), color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.weight(.3f))
                }
            } else if (selectedTab == 3) {
                PlatformDirectory(
                    query = query,
                    onQueryChange = { query = it },
                    onNavigate = { selectedTab = it },
                    onOpenPlatform = { url ->
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    }
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("♫", color = Gold, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text("Music", fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text("Nova", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Gold)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.Wifi, contentDescription = "Online", tint = Gold)
                    }
                    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF33291D), Color(0xFFD1A34E)))).padding(20.dp)) {
                        Text("MUSIC, STREAMED BEAUTIFULLY", color = Color.White.copy(alpha = .78f), fontSize = 11.sp, letterSpacing = 1.4.sp)
                        Text("Your world.\nYour soundtrack.", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text("Discover music and play instantly online.", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        placeholder = { Text("Search songs, artists, genres…") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            IconButton(onClick = { loadMusic(query) }) { Icon(Icons.Default.ArrowForward, "Search", tint = Gold) }
                        },
                        singleLine = true, shape = RoundedCornerShape(18.dp)
                    )
                    val musicCategories = listOf(
                        "For You" to "",
                        "Hindi" to "Hindi",
                        "Bollywood" to "Bollywood",
                        "Punjabi" to "Punjabi",
                        "Haryanvi" to "Haryanvi",
                        "Bhojpuri" to "Bhojpuri",
                        "Marathi" to "Marathi",
                        "Bengali" to "Bengali",
                        "Tamil" to "Tamil",
                        "Telugu" to "Telugu",
                        "Kannada" to "Kannada",
                        "Malayalam" to "Malayalam",
                        "Gujarati" to "Gujarati",
                        "Odia" to "Odia",
                        "Assamese" to "Assamese",
                        "Urdu" to "Urdu",
                        "Kashmiri" to "Kashmiri",
                        "Konkani" to "Konkani",
                        "Manipuri" to "Manipuri",
                        "Sanskrit" to "Sanskrit",
                        "Sindhi" to "Sindhi",
                        "Dogri" to "Dogri",
                        "Santali" to "Santali",
                        "Maithili" to "Maithili",
                        "Rap" to "Rap hip hop",
                        "English" to "English pop",
                        "Pop" to "Pop",
                        "Rock" to "Rock",
                        "EDM" to "EDM electronic",
                        "Devotional" to "Devotional"
                    )
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        musicCategories.forEach { (label, searchTerm) ->
                            FilterChip(
                                selected = selectedGenre == label,
                                onClick = {
                                    selectedGenre = label
                                    query = searchTerm
                                    loadMusic(searchTerm.ifBlank { null })
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Gold.copy(alpha = .18f),
                                    selectedLabelColor = Ink
                                )
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (query.isBlank()) "Trending now" else "$selectedGenre music", Modifier.weight(1f), fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { query = ""; selectedGenre = "For You"; loadMusic() }) { Text("Explore", color = Gold) }
                    }
                    when {
                        loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
                        error != null -> Box(Modifier.fillMaxWidth().weight(1f).padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(error!!, color = Muted)
                                TextButton(onClick = { loadMusic(if (query.isBlank()) null else query) }) { Text("Try again", color = Gold) }
                            }
                        }
                        else -> LazyColumn(Modifier.weight(1f)) {
                            itemsIndexed(tracks) { index, track ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { playTrack(index) }.padding(horizontal = 20.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Artwork(track.artworkUrl, Modifier.size(54.dp), 28.dp)
                                    Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
                                        Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Text(track.artist, color = Muted, fontSize = 12.sp, maxLines = 1)
                                    }
                                    Text(time(track.durationSeconds * 1000L), color = Muted, fontSize = 12.sp)
                                    IconButton(onClick = { playTrack(index) }) { Icon(Icons.Default.PlayCircle, "Play", tint = Gold, modifier = Modifier.size(30.dp)) }
                                }
                            }
                        }
                    }
                    if (player?.currentMediaItem != null) {
                        Row(Modifier.fillMaxWidth().clickable { fullPlayer = true }.background(Color.White).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Artwork(artworkUrl, Modifier.size(42.dp), 22.dp)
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
                        listOf("Home", "Search", "Library", "Platforms", "Profile").forEachIndexed { i, label ->
                            NavigationBarItem(
                                selected = selectedTab == i, onClick = {
                                    selectedTab = i
                                    if (i == 1) { /* Search field remains ready above */ }
                                },
                                icon = { Icon(listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic, Icons.Default.Public, Icons.Default.Person)[i], null) },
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
private fun PlatformDirectory(
    query: String,
    onQueryChange: (String) -> Unit,
    onNavigate: (Int) -> Unit,
    onOpenPlatform: (String) -> Unit
) {
    val platforms = listOf(
        Triple("Spotify", "Music streaming • Free tier and paid plans", "https://open.spotify.com/search/"),
        Triple("YouTube Music", "Official music videos and music catalog", "https://music.youtube.com/search?q="),
        Triple("JioSaavn", "Indian and international music", "https://www.jiosaavn.com/search/"),
        Triple("Amazon Music", "Music streaming by Amazon", "https://music.amazon.in/search/"),
        Triple("Apple Music", "Apple's music catalog", "https://music.apple.com/in/search?term="),
        Triple("SoundCloud", "Independent artists, remixes and DJ sets", "https://soundcloud.com/search?q="),
        Triple("Audiomack", "Hip-hop, rap and independent music", "https://audiomack.com/search/"),
        Triple("Deezer", "International music streaming", "https://www.deezer.com/search/"),
        Triple("Bandcamp", "Independent artists and releases", "https://bandcamp.com/search?q="),
        Triple("Audius", "Free independent music • Also playable inside MusicNova", "https://audius.co/search/"),
        Triple("Jamendo", "Independent music with track-specific licensing", "https://www.jamendo.com/search")
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text("Music platforms", fontSize = 27.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 24.dp))
        Text("Search on other services and open their official app or website.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp, bottom = 18.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Song, artist, album…") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp)
        )
        Text("Choose a platform", fontWeight = FontWeight.SemiBold, fontSize = 18.sp, modifier = Modifier.padding(vertical = 16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(platforms) { _, platform ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable {
                        val encoded = Uri.encode(query.ifBlank { "popular music" })
                        onOpenPlatform(platform.third + encoded)
                    },
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Color(0xFF3C3024), Color(0xFFE2BC73)))), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.MusicNote, null, tint = Color.White, modifier = Modifier.size(25.dp))
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
                            Text(platform.first, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(platform.second, color = Muted, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.OpenInNew, null, tint = Gold)
                    }
                }
            }
        }
        Text("Availability, subscriptions, ads and playback are controlled by each provider. MusicNova does not bypass their restrictions.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 12.dp))
        NavigationBar(containerColor = Color.White) {
            listOf("Home", "Search", "Library", "Platforms", "Profile").forEachIndexed { index, label ->
                NavigationBarItem(
                    selected = index == 3,
                    onClick = { onNavigate(index) },
                    icon = { Icon(listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic, Icons.Default.Public, Icons.Default.Person)[index], null) },
                    label = { Text(label) }
                )
            }
        }
    }
}

private fun time(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
