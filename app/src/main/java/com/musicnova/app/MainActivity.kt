package com.musicnova.app

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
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
        controllerFuture?.addListener(
            { runCatching { controller = controllerFuture?.get() } },
            MoreExecutors.directExecutor()
        )
        setContent { MusicNovaApp(controller) }
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onDestroy()
    }
}

@Composable
private fun Artwork(
    url: String?,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 30.dp
) {
    Box(
        modifier.clip(RoundedCornerShape(15.dp))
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
    val context = LocalContext.current
    var tracks by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var homeQuery by remember { mutableStateOf("") }
    var platformQuery by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("For You") }
    var loadingOnline by remember { mutableStateOf(true) }
    var onlineError by remember { mutableStateOf<String?>(null) }

    var localSongs by remember { mutableStateOf<List<LocalSong>>(emptyList()) }
    var localQuery by remember { mutableStateOf("") }
    var localSort by remember { mutableStateOf("Recently added") }
    var localLoading by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    val audioPermission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var fullPlayer by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("MusicNova") }
    var artist by remember { mutableStateOf("Discover independent music") }
    var artworkUrl by remember { mutableStateOf<String?>(null) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    fun loadOnline(search: String? = null) {
        scope.launch {
            loadingOnline = true
            onlineError = null
            try {
                tracks = if (search.isNullOrBlank()) AudiusRepository.trending()
                else AudiusRepository.search(search)
                if (tracks.isEmpty()) onlineError = "No playable tracks found. Try another search."
            } catch (_: Exception) {
                onlineError = "Music catalog is temporarily unavailable. Check your internet and try again."
            } finally {
                loadingOnline = false
            }
        }
    }

    fun loadLocalSongs() {
        if (!hasAudioPermission) return
        scope.launch {
            localLoading = true
            localError = null
            try {
                localSongs = LocalAudioRepository.load(context)
                if (localSongs.isEmpty()) localError = "No music files were found in the device media library."
            } catch (_: SecurityException) {
                hasAudioPermission = false
                localError = "Audio permission was revoked. Allow access to scan your songs."
            } catch (_: Exception) {
                localError = "Could not read the device music library. Please try again."
            } finally {
                localLoading = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) loadLocalSongs()
        else localError = "MusicNova needs audio permission to show songs stored on your phone."
    }

    fun requestLibraryAccess() {
        if (ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED) {
            hasAudioPermission = true
            loadLocalSongs()
        } else {
            permissionLauncher.launch(audioPermission)
        }
    }

    fun playOnline(index: Int) {
        val activePlayer = player ?: return
        val selected = tracks.getOrNull(index) ?: return
        val queue = tracks.map { track ->
            MediaItem.Builder()
                .setMediaId("audius:${track.id}")
                .setUri(track.streamUrl)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle("Audius")
                        .setArtworkUri(track.artworkUrl?.let(Uri::parse))
                        .build()
                )
                .build()
        }
        activePlayer.setMediaItems(queue, index, 0L)
        activePlayer.prepare()
        activePlayer.play()
        title = selected.title
        artist = selected.artist
        artworkUrl = selected.artworkUrl
        fullPlayer = true
    }

    fun playLocal(index: Int, queueSongs: List<LocalSong>) {
        val activePlayer = player ?: return
        val selected = queueSongs.getOrNull(index) ?: return
        val queue = queueSongs.map { song ->
            MediaItem.Builder()
                .setMediaId("local:${song.id}")
                .setUri(Uri.parse(song.contentUri))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .setAlbumTitle(song.album)
                        .setArtworkUri(song.artworkUri?.let(Uri::parse))
                        .build()
                )
                .build()
        }
        activePlayer.setMediaItems(queue, index, 0L)
        activePlayer.prepare()
        activePlayer.play()
        title = selected.title
        artist = selected.artist
        artworkUrl = selected.artworkUri
        fullPlayer = true
    }

    LaunchedEffect(Unit) { loadOnline() }
    LaunchedEffect(player) {
        while (true) {
            player?.let { p ->
                position = p.currentPosition.coerceAtLeast(0L)
                duration = p.duration.takeIf { it > 0L } ?: 0L
                playing = p.isPlaying
                p.mediaMetadata.title?.toString()?.takeIf(String::isNotBlank)?.let { title = it }
                p.mediaMetadata.artist?.toString()?.takeIf(String::isNotBlank)?.let { artist = it }
                p.mediaMetadata.artworkUri?.toString()?.let { artworkUrl = it }
            }
            delay(400)
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Gold,
            secondary = Gold,
            background = Ivory,
            surface = Color.White,
            onBackground = Ink,
            onSurface = Ink
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Ivory) {
            Column(Modifier.fillMaxSize()) {
                if (fullPlayer) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        FullPlayer(
                            title = title,
                            artist = artist,
                            artworkUrl = artworkUrl,
                            position = position,
                            duration = duration,
                            playing = playing,
                            player = player,
                            onBack = { fullPlayer = false }
                        )
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("♫", color = Gold, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text("Music", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text("Nova", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Gold)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.GraphicEq, contentDescription = "MusicNova", tint = Gold)
                    }

                    Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (selectedTab) {
                        0 -> HomeScreen(
                            tracks = tracks,
                            query = homeQuery,
                            onQueryChange = { homeQuery = it },
                            selectedGenre = selectedGenre,
                            onGenreSelected = { label, term ->
                                selectedGenre = label
                                homeQuery = term
                                loadOnline(term.ifBlank { null })
                            },
                            loading = loadingOnline,
                            error = onlineError,
                            onSearch = { loadOnline(homeQuery) },
                            onRetry = { loadOnline(homeQuery.ifBlank { null }) },
                            onPlay = ::playOnline,
                            onExplore = {
                                homeQuery = ""
                                selectedGenre = "For You"
                                loadOnline()
                            }
                        )
                        1 -> LibraryScreen(
                            songs = localSongs,
                            query = localQuery,
                            onQueryChange = { localQuery = it },
                            sort = localSort,
                            onSortChange = { localSort = it },
                            hasPermission = hasAudioPermission,
                            loading = localLoading,
                            error = localError,
                            onRequestPermission = ::requestLibraryAccess,
                            onRefresh = ::loadLocalSongs,
                            onPlay = ::playLocal
                        )
                        else -> PlatformScreen(
                            query = platformQuery,
                            onQueryChange = { platformQuery = it },
                            onOpen = { url ->
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            }
                        )
                    }
                    }

                    if (player?.currentMediaItem != null) {
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { fullPlayer = true }
                                .background(Color.White)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Artwork(artworkUrl, Modifier.size(44.dp), 22.dp)
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(artist, color = Muted, fontSize = 12.sp, maxLines = 1)
                            }
                            IconButton(onClick = { if (playing) player.pause() else player.play() }) {
                                Icon(
                                    if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (playing) "Pause" else "Play",
                                    tint = Gold
                                )
                            }
                            IconButton(onClick = { player.seekToNextMediaItem() }) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Ink)
                            }
                        }
                    }
                }

                NavigationBar(containerColor = Color.White) {
                    val labels = listOf("Home", "My Library", "Platforms")
                    val icons = listOf(Icons.Default.Home, Icons.Default.LibraryMusic, Icons.Default.Public)
                    labels.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = {
                                fullPlayer = false
                                selectedTab = index
                                if (index == 1) requestLibraryAccess()
                            },
                            icon = { Icon(icons[index], contentDescription = label) },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    tracks: List<OnlineTrack>,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedGenre: String,
    onGenreSelected: (String, String) -> Unit,
    loading: Boolean,
    error: String?,
    onSearch: () -> Unit,
    onRetry: () -> Unit,
    onPlay: (Int) -> Unit,
    onExplore: () -> Unit
) {
    val categories = listOf(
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
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF33291D), Color(0xFFD1A34E))))
                .padding(19.dp)
        ) {
            Text("MUSIC, STREAMED BEAUTIFULLY", color = Color.White.copy(alpha = .8f), fontSize = 10.sp, letterSpacing = 1.3.sp)
            Text("Your world. Your soundtrack.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("Discover independent music and play instantly.", color = Color.White.copy(alpha = .85f), fontSize = 12.sp)
        }
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            placeholder = { Text("Search songs or artists…") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                IconButton(onClick = onSearch) { Icon(Icons.Default.ArrowForward, "Search", tint = Gold) }
            },
            singleLine = true,
            shape = RoundedCornerShape(17.dp)
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            categories.forEach { (label, term) ->
                FilterChip(
                    selected = selectedGenre == label,
                    onClick = { onGenreSelected(label, term) },
                    label = { Text(label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Gold.copy(alpha = .18f))
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (query.isBlank()) "Trending now" else "Search results", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onExplore) { Text("Explore", color = Gold) }
        }
        when {
            loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Gold)
            }
            error != null -> Box(Modifier.fillMaxWidth().weight(1f).padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error, color = Muted)
                    TextButton(onClick = onRetry) { Text("Try again", color = Gold) }
                }
            }
            else -> LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPlay(index) }.padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Artwork(track.artworkUrl, Modifier.size(54.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(track.artist, color = Muted, fontSize = 12.sp, maxLines = 1)
                        }
                        Text(time(track.durationSeconds * 1000L), color = Muted, fontSize = 12.sp)
                        IconButton(onClick = { onPlay(index) }) {
                            Icon(Icons.Default.PlayCircle, "Play", tint = Gold, modifier = Modifier.size(29.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    songs: List<LocalSong>,
    query: String,
    onQueryChange: (String) -> Unit,
    sort: String,
    onSortChange: (String) -> Unit,
    hasPermission: Boolean,
    loading: Boolean,
    error: String?,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onPlay: (Int, List<LocalSong>) -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val visibleSongs = remember(songs, query, sort) {
        val filtered = songs.filter {
            query.isBlank() ||
                it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
        }
        when (sort) {
            "Title" -> filtered.sortedBy { it.title.lowercase() }
            "Artist" -> filtered.sortedBy { it.artist.lowercase() }
            else -> filtered.sortedByDescending { it.dateAddedSeconds }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("My Library", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(if (hasPermission) "${songs.size} songs on this device" else "Your music stays on your phone", color = Muted, fontSize = 12.sp)
            }
            Box {
                IconButton(onClick = { sortMenuExpanded = true }) { Icon(Icons.Default.Sort, "Sort songs", tint = Gold) }
                DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                    listOf("Title", "Artist", "Recently added").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = { onSortChange(option); sortMenuExpanded = false }
                        )
                    }
                }
            }
            IconButton(onClick = onRefresh, enabled = hasPermission && !loading) {
                Icon(Icons.Default.Refresh, "Refresh library", tint = Gold)
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
            placeholder = { Text("Search title, artist or album…") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )
        when {
            !hasPermission -> Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.LibraryMusic, null, tint = Gold, modifier = Modifier.size(54.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Allow access to your audio", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        "MusicNova uses Android MediaStore to list music on this device. Your files are not uploaded.",
                        color = Muted,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = onRequestPermission, colors = ButtonDefaults.buttonColors(containerColor = Gold)) {
                        Text("Allow audio access", color = Color.White)
                    }
                }
            }
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Gold)
            }
            visibleSongs.isEmpty() -> Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error ?: "No matching songs", fontWeight = FontWeight.SemiBold, color = Muted)
                    TextButton(onClick = onRefresh) { Text("Scan again", color = Gold) }
                }
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(visibleSongs, key = { _, song -> song.id }) { index, song ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPlay(index, visibleSongs) }
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Artwork(song.artworkUri, Modifier.size(52.dp), 25.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(song.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(
                                "${song.artist} • ${song.album}",
                                color = Muted,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                        Text(time(song.durationMs), color = Muted, fontSize = 12.sp)
                        IconButton(onClick = { onPlay(index, visibleSongs) }) {
                            Icon(Icons.Default.PlayCircle, "Play", tint = Gold, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpen: (String) -> Unit
) {
    val platforms = listOf(
        Triple("Spotify", "Official Spotify search", "https://open.spotify.com/search/"),
        Triple("YouTube Music", "Official YouTube Music search", "https://music.youtube.com/search?q="),
        Triple("JioSaavn", "Official JioSaavn search", "https://www.jiosaavn.com/search/"),
        Triple("Amazon Music", "Official Amazon Music search", "https://music.amazon.in/search/"),
        Triple("Apple Music", "Official Apple Music search", "https://music.apple.com/in/search?term="),
        Triple("SoundCloud", "Independent artists and DJ sets", "https://soundcloud.com/search?q="),
        Triple("Audiomack", "Hip-hop and independent music", "https://audiomack.com/search/"),
        Triple("Deezer", "Official Deezer search", "https://www.deezer.com/search/"),
        Triple("Bandcamp", "Independent artists and releases", "https://bandcamp.com/search?q="),
        Triple("Audius", "Independent music • also playable on Home", "https://audius.co/search/"),
        Triple("Jamendo", "Independent music and artist licensing", "https://www.jamendo.com/search")
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text("Music platforms", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
        Text("Search a song or artist, then open the provider.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            placeholder = { Text("Song, artist or album…") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(platforms, key = { it.first }) { platform ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable {
                        onOpen(platform.third + Uri.encode(query.ifBlank { "popular music" }))
                    },
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(17.dp)
                ) {
                    Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(13.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF3C3024), Color(0xFFE2BC73)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MusicNote, null, tint = Color.White)
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(platform.first, fontWeight = FontWeight.Bold)
                            Text(platform.second, color = Muted, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.OpenInNew, null, tint = Gold)
                    }
                }
            }
        }
        Text(
            "Provider availability, subscriptions, ads and playback are controlled by each service. MusicNova does not bypass restrictions.",
            color = Muted,
            fontSize = 11.sp,
            modifier = Modifier.padding(vertical = 10.dp)
        )
    }
}

@Composable
private fun FullPlayer(
    title: String,
    artist: String,
    artworkUrl: String?,
    position: Long,
    duration: Long,
    playing: Boolean,
    player: MediaController?,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.KeyboardArrowDown, "Back") }
            Text("NOW PLAYING", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
            Icon(Icons.Default.GraphicEq, contentDescription = "MusicNova", tint = Gold)
        }
        Spacer(Modifier.weight(1f))
        Artwork(artworkUrl, Modifier.fillMaxWidth().aspectRatio(1f), 90.dp)
        Spacer(Modifier.height(26.dp))
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(artist, color = Muted, fontSize = 15.sp, maxLines = 1)
        Slider(
            value = if (duration > 0L) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
            onValueChange = { player?.seekTo(it.toLong()) },
            valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
            colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(time(position), color = Muted, fontSize = 12.sp)
            Text(time(duration), color = Muted, fontSize = 12.sp)
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { player?.shuffleModeEnabled = !(player?.shuffleModeEnabled ?: false) }) {
                Icon(Icons.Default.Shuffle, "Shuffle", tint = Gold)
            }
            IconButton(onClick = { player?.seekToPreviousMediaItem() }) {
                Icon(Icons.Default.SkipPrevious, "Previous", modifier = Modifier.size(36.dp))
            }
            IconButton(
                onClick = { if (playing) player?.pause() else player?.play() },
                modifier = Modifier.size(72.dp).background(Gold, CircleShape)
            ) {
                Icon(
                    if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    if (playing) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
            IconButton(onClick = { player?.seekToNextMediaItem() }) {
                Icon(Icons.Default.SkipNext, "Next", modifier = Modifier.size(36.dp))
            }
            IconButton(
                onClick = {
                    player?.repeatMode = if (player?.repeatMode == Player.REPEAT_MODE_OFF) {
                        Player.REPEAT_MODE_ALL
                    } else {
                        Player.REPEAT_MODE_OFF
                    }
                }
            ) {
                Icon(Icons.Default.Repeat, "Repeat", tint = Gold)
            }
        }
        Text(
            "Audius streams and phone audio use the same player queue.",
            Modifier.align(Alignment.CenterHorizontally).padding(bottom = 24.dp),
            color = Muted,
            fontSize = 11.sp
        )
        Spacer(Modifier.weight(.3f))
    }
}

private fun time(ms: Long): String {
    val seconds = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(seconds / 60L, seconds % 60L)
}
