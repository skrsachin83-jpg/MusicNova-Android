package com.musicnova.app

import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.animation.animateColorAsState
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.tween
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import androidx.palette.graphics.Palette
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
private fun Artwork(url: String?, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF25202B), MusicNovaColors.Accent))),
        contentAlignment = Alignment.Center
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(model = url, contentDescription = "Album artwork", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else Icon(Icons.Default.MusicNote, null, tint = MusicNovaColors.Text, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun MusicNovaApp(player: MediaController?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tracks by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var localTracks by remember { mutableStateOf<List<LocalTrack>>(emptyList()) }
    var localPermissionGranted by remember { mutableStateOf(LocalMusicRepository.hasAudioPermission(context)) }
    var localLoading by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var localQuery by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("For You") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var fullPlayer by remember { mutableStateOf(false) }
    var lyricsScreen by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("MusicNova") }
    var artist by remember { mutableStateOf("Discover independent music") }
    var artworkUrl by remember { mutableStateOf<String?>(null) }
    var currentMediaId by remember { mutableStateOf<String?>(null) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var repeatEnabled by remember { mutableStateOf(false) }
    var liked by remember { mutableStateOf(false) }
    var lyrics by remember { mutableStateOf<LyricsResult?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }
    val companionTrack by CompanionPlaybackState.track.collectAsState()
    var companionPosition by remember { mutableLongStateOf(0L) }
    var companionLyrics by remember { mutableStateOf<LyricsResult?>(null) }
    var companionEnabled by remember { mutableStateOf(CompanionPlaybackState.isListenerEnabled(context)) }
    var albumPalette by remember { mutableStateOf(AlbumPalette.Default) }
    val animatedPalette = AlbumPalette(
        dominant = animateColorAsState(albumPalette.dominant, animationSpec = tween(700), label = "album-dominant").value,
        vibrant = animateColorAsState(albumPalette.vibrant, animationSpec = tween(700), label = "album-vibrant").value,
        muted = animateColorAsState(albumPalette.muted, animationSpec = tween(700), label = "album-muted").value
    )

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        localPermissionGranted = granted
        if (!granted) localError = "Audio permission was not granted. You can enable it in app settings."
    }

    fun refreshLocalLibrary() {
        if (!localPermissionGranted) return
        scope.launch {
            localLoading = true
            localError = null
            try {
                localTracks = LocalMusicRepository.load(context)
            } catch (exception: Exception) {
                localError = exception.localizedMessage ?: "Unable to read local music."
            } finally {
                localLoading = false
            }
        }
    }

    fun localMediaItems(queue: List<LocalTrack>): List<MediaItem> = queue.map { track ->
        MediaItem.Builder()
            .setMediaId("local:${track.id}")
            .setUri(track.contentUri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .setArtworkUri(track.artworkUri)
                    .build()
            )
            .build()
    }

    fun playLocalQueue(queue: List<LocalTrack>, startIndex: Int, shuffle: Boolean = false) {
        val activePlayer = player ?: return
        if (queue.isEmpty()) return
        val items = localMediaItems(queue)
        activePlayer.shuffleModeEnabled = shuffle
        activePlayer.setMediaItems(items, startIndex.coerceIn(items.indices), 0L)
        activePlayer.prepare()
        activePlayer.play()
        val selected = queue[startIndex.coerceIn(queue.indices)]
        title = selected.title
        artist = selected.artist
        artworkUrl = selected.artworkUri?.toString()
        currentMediaId = "local:${selected.id}"
        duration = selected.durationMs
        lyrics = null
        val localLikeKey = "like_" + (title + "_" + artist).hashCode()
        liked = context.getSharedPreferences("musicnova_likes", 0).getBoolean(localLikeKey, false)
        fullPlayer = true
        lyricsScreen = false
    }

    LaunchedEffect(selectedTab, localPermissionGranted) {
        if (selectedTab == 2 && localPermissionGranted && localTracks.isEmpty()) refreshLocalLibrary()
    }

    fun loadMusic(search: String? = null) {
        scope.launch {
            loading = true
            error = null
            try {
                tracks = if (search.isNullOrBlank()) AudiusRepository.trending() else AudiusRepository.search(search)
                if (tracks.isEmpty()) error = "No playable tracks found. Try another search."
            } catch (_: Exception) {
                error = "Music catalog is temporarily unavailable. Check your internet and try again."
            } finally { loading = false }
        }
    }

    fun loadLyrics(trackTitle: String, trackArtist: String, trackDuration: Long) {
        scope.launch {
            lyricsLoading = true
            lyrics = null
            lyrics = runCatching { LyricsRepository.load(context, trackTitle, trackArtist, trackDuration) }
                .getOrElse { LyricsResult(emptyList()) }
            lyricsLoading = false
        }
    }

    fun updateLikeState(trackTitle: String, trackArtist: String) {
        val key = "like_" + (trackTitle + "_" + trackArtist).hashCode()
        liked = context.getSharedPreferences("musicnova_likes", 0).getBoolean(key, false)
    }

    fun toggleLike() {
        val key = "like_" + (title + "_" + artist).hashCode()
        val next = !liked
        liked = next
        context.getSharedPreferences("musicnova_likes", 0).edit().putBoolean(key, next).apply()
    }

    fun playTrack(index: Int) {
        val selected = tracks.getOrNull(index) ?: return
        val items = tracks.map { track ->
            MediaItem.Builder().setMediaId(track.id).setUri(track.streamUrl)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist)
                    .setArtworkUri(track.artworkUrl?.let(Uri::parse)).build()).build()
        }
        player?.setMediaItems(items, index, 0L)
        player?.prepare()
        player?.play()
        title = selected.title
        artist = selected.artist
        artworkUrl = selected.artworkUrl
        currentMediaId = selected.id
        duration = selected.durationSeconds * 1000L
        lyrics = null
        updateLikeState(title, artist)
        fullPlayer = true
        lyricsScreen = false
    }

    LaunchedEffect(Unit) { loadMusic() }
    LaunchedEffect(selectedTab) {
        if (selectedTab == 4) while (true) {
            companionEnabled = CompanionPlaybackState.isListenerEnabled(context)
            delay(1000L)
        }
    }
    LaunchedEffect(companionTrack?.sessionId, companionTrack?.title, companionTrack?.artist, companionTrack?.durationMs) {
        val t = companionTrack
        if (t == null) {
            companionLyrics = null
        } else {
            title = t.title
            artist = t.artist
            artworkUrl = t.artworkUri
            companionLyrics = runCatching {
                LyricsRepository.load(context, t.title, t.artist, t.durationMs)
            }.getOrElse { LyricsResult(emptyList()) }
        }
    }
    LaunchedEffect(companionTrack?.sessionId) {
        while (true) {
            val active = CompanionPlaybackState.track.value ?: break
            companionPosition = CompanionPlaybackState.estimatedPositionMs(active)
            delay(100L)
        }
    }

    LaunchedEffect(player) {
        while (true) {
            player?.let { p ->
                position = p.currentPosition.coerceAtLeast(0L)
                duration = p.duration.takeIf { it > 0L } ?: duration
                playing = p.isPlaying
                shuffleEnabled = p.shuffleModeEnabled
                repeatEnabled = p.repeatMode != Player.REPEAT_MODE_OFF
                val metadataTitle = p.mediaMetadata.title?.toString().orEmpty()
                val metadataArtist = p.mediaMetadata.artist?.toString().orEmpty()
                val metadataId = p.currentMediaItem?.mediaId
                if (metadataTitle.isNotBlank() && (metadataTitle != title || metadataId != currentMediaId)) {
                    title = metadataTitle
                    if (metadataArtist.isNotBlank()) artist = metadataArtist
                    artworkUrl = p.mediaMetadata.artworkUri?.toString()
                    currentMediaId = metadataId
                }
            }
            delay(100)
        }
    }

    LaunchedEffect(currentMediaId, title, artist, duration) {
        if (currentMediaId != null && duration > 0L) {
            updateLikeState(title, artist)
            loadLyrics(title, artist, duration)
        }
    }

    LaunchedEffect(artworkUrl) {
        val url = artworkUrl ?: return@LaunchedEffect
        runCatching {
            val request = ImageRequest.Builder(context).data(url).allowHardware(false).build()
            val result = context.imageLoader.execute(request)
            val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
            if (bitmap != null) {
                val palette = Palette.from(bitmap).maximumColorCount(16).generate()
                albumPalette = AlbumPalette(
                    dominant = Color(palette.dominantSwatch?.rgb ?: MusicNovaColors.Surface.value.toInt()),
                    vibrant = Color(palette.vibrantSwatch?.rgb ?: palette.lightVibrantSwatch?.rgb ?: MusicNovaColors.Accent.value.toInt()),
                    muted = Color(palette.mutedSwatch?.rgb ?: palette.darkMutedSwatch?.rgb ?: 0xFF756B5D.toInt())
                )
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = MusicNovaColors.Accent,
        secondary = MusicNovaColors.Accent,
        background = MusicNovaColors.Background,
        surface = MusicNovaColors.Surface,
        onBackground = MusicNovaColors.Text,
        onSurface = MusicNovaColors.Text
    ), typography = Typography(
        headlineLarge = MaterialTheme.typography.headlineLarge.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        titleLarge = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontFamily = Inter),
        bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontFamily = Inter)
    )) {
        Surface(Modifier.fillMaxSize(), color = MusicNovaColors.Background) {
            when {
                companionTrack != null && fullPlayer && lyricsScreen -> SyncedLyricsScreen(
                    title = companionTrack!!.title, artist = companionTrack!!.artist,
                    lyrics = companionLyrics, positionMs = companionPosition,
                    highlightColor = animatedPalette.vibrant, onBack = { lyricsScreen = false }
                )
                companionTrack != null && fullPlayer -> NowPlayingScreen(
                    title = companionTrack!!.title, artist = companionTrack!!.artist,
                    artworkUrl = companionTrack!!.artworkUri, palette = animatedPalette,
                    positionMs = companionPosition, durationMs = companionTrack!!.durationMs,
                    isPlaying = companionTrack!!.isPlaying, isLiked = false,
                    shuffleEnabled = false, repeatEnabled = false, lyrics = companionLyrics,
                    onLike = {}, onSeek = {}, onShuffle = {}, onPrevious = {}, onPlayPause = {},
                    onNext = {}, onRepeat = {}, onLyrics = { lyricsScreen = true },
                    onBack = { fullPlayer = false }, companionMode = true,
                    onLockScreenLyrics = { runCatching { context.startActivity(Intent(context, LockScreenLyricsActivity::class.java)) } }
                )
                lyricsScreen -> SyncedLyricsScreen(
                    title = title, artist = artist, lyrics = lyrics, positionMs = position,
                    highlightColor = animatedPalette.vibrant, onBack = { lyricsScreen = false }
                )
                fullPlayer -> NowPlayingScreen(
                    title = title, artist = artist, artworkUrl = artworkUrl, palette = animatedPalette,
                    positionMs = position, durationMs = duration, isPlaying = playing, isLiked = liked,
                    shuffleEnabled = shuffleEnabled, repeatEnabled = repeatEnabled, lyrics = lyrics,
                    onLike = ::toggleLike,
                    onSeek = { player?.seekTo(it) },
                    onShuffle = { player?.shuffleModeEnabled = !(player?.shuffleModeEnabled ?: false) },
                    onPrevious = { player?.seekToPreviousMediaItem() },
                    onPlayPause = { if (playing) player?.pause() else player?.play() },
                    onNext = { player?.seekToNextMediaItem() },
                    onRepeat = {
                        player?.repeatMode = when (player?.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                    },
                    onLyrics = { lyricsScreen = true },
                    onBack = { fullPlayer = false }
                )
                selectedTab == 2 -> LocalMusicLibraryScreen(
                    permissionGranted = localPermissionGranted,
                    tracks = localTracks,
                    loading = localLoading,
                    error = localError,
                    query = localQuery,
                    onQueryChange = { localQuery = it },
                    onRequestPermission = {
                        audioPermissionLauncher.launch(LocalMusicRepository.requiredPermission())
                    },
                    onOpenAppSettings = {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                    },
                    onRefresh = ::refreshLocalLibrary,
                    onPlayQueue = { queue, index -> playLocalQueue(queue, index) },
                    onShuffleAll = { queue -> playLocalQueue(queue, 0, shuffle = true) },
                    onNavigate = { selectedTab = it }
                )
                selectedTab == 3 -> PlatformDirectory(
                    query = query, onQueryChange = { query = it }, onNavigate = { selectedTab = it },
                    onOpenPlatform = { url -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
                )
                selectedTab == 4 -> MusicNovaSettingsScreen(
                    companionEnabled = companionEnabled,
                    onBack = { selectedTab = 0 },
                    onEnableCompanion = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } },
                    onSetWallpaper = {
                        val wallpaperIntent = Intent(android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                            .putExtra(
                                android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                                ComponentName(context, MusicWallpaperService::class.java)
                            )
                        runCatching { context.startActivity(wallpaperIntent) }
                    }
                )
                else -> HomeScreen(
                    tracks = tracks, query = query, selectedGenre = selectedGenre, loading = loading, error = error,
                    player = player, title = title, artist = artist, artworkUrl = artworkUrl, playing = playing,
                    selectedTab = selectedTab, onQueryChange = { query = it }, onSearch = { loadMusic(query) },
                    onGenre = { label, term -> selectedGenre = label; query = term; loadMusic(term.ifBlank { null }) },
                    onExplore = { query = ""; selectedGenre = "For You"; loadMusic() },
                    onPlay = ::playTrack, onTab = { selectedTab = it },
                    onOpenPlayer = { fullPlayer = true },
                    onTogglePlay = { if (playing) player?.pause() else player?.play() },
                    companionTrack = companionTrack,
                    onOpenCompanion = { fullPlayer = true }
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    tracks: List<OnlineTrack>, query: String, selectedGenre: String, loading: Boolean, error: String?,
    player: MediaController?, title: String, artist: String, artworkUrl: String?, playing: Boolean,
    selectedTab: Int, onQueryChange: (String) -> Unit, onSearch: () -> Unit,
    onGenre: (String, String) -> Unit, onExplore: () -> Unit, onPlay: (Int) -> Unit,
    onTab: (Int) -> Unit, onOpenPlayer: () -> Unit, onTogglePlay: () -> Unit,
    companionTrack: CompanionTrack? = null, onOpenCompanion: () -> Unit = {}
) {
    val categories = listOf(
        "For You" to "", "Hindi" to "Hindi", "Bollywood" to "Bollywood", "Punjabi" to "Punjabi",
        "Haryanvi" to "Haryanvi", "Bhojpuri" to "Bhojpuri", "Marathi" to "Marathi", "Bengali" to "Bengali",
        "Tamil" to "Tamil", "Telugu" to "Telugu", "Kannada" to "Kannada", "Malayalam" to "Malayalam",
        "Gujarati" to "Gujarati", "Odia" to "Odia", "Assamese" to "Assamese", "Urdu" to "Urdu",
        "Kashmiri" to "Kashmiri", "Konkani" to "Konkani", "Manipuri" to "Manipuri", "Sanskrit" to "Sanskrit",
        "Sindhi" to "Sindhi", "Dogri" to "Dogri", "Santali" to "Santali", "Maithili" to "Maithili",
        "Rap" to "Rap hip hop", "English" to "English pop", "Pop" to "Pop", "Rock" to "Rock",
        "EDM" to "EDM electronic", "Devotional" to "Devotional"
    )
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("♫", color = MusicNovaColors.Accent, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Text("Music", color = MusicNovaColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Nova", color = MusicNovaColors.Accent, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.Wifi, "Online", tint = MusicNovaColors.Accent)
        }
        if (companionTrack != null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp)).background(MusicNovaColors.Surface)
                    .clickable(onClick = onOpenCompanion).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Artwork(companionTrack.artworkUri, Modifier.size(46.dp))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text("PLAYING IN ANOTHER APP", color = MusicNovaColors.Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(companionTrack.title, color = MusicNovaColors.Text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(companionTrack.artist, color = MusicNovaColors.SecondaryText, fontSize = 11.sp, maxLines = 1)
                }
                Icon(Icons.Default.ChevronRight, null, tint = MusicNovaColors.Accent)
            }
        }
        Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF101A2B), Color(0xFF252044), Color(0xFF11131D))))
            .padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.mipmap.ic_launcher),
                contentDescription = "MusicNova logo",
                modifier = Modifier.size(104.dp),
                contentScale = ContentScale.Fit
            )
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("MUSICNOVA", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text("PLAY • DISCOVER • ENJOY", color = Color(0xFFB9A6FF), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                Text("Your world. Your soundtrack.", color = Color.White.copy(alpha = .82f), fontSize = 12.sp)
            }
        }
        OutlinedTextField(
            value = query, onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            placeholder = { Text("Search songs, artists, genres…") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = { IconButton(onClick = onSearch) { Icon(Icons.Default.ArrowForward, "Search", tint = MusicNovaColors.Accent) } },
            singleLine = true, shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MusicNovaColors.Text, unfocusedTextColor = MusicNovaColors.Text,
                focusedBorderColor = MusicNovaColors.Accent, unfocusedBorderColor = MusicNovaColors.SecondaryText
            )
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            categories.forEach { (label, term) ->
                FilterChip(
                    selected = selectedGenre == label, onClick = { onGenre(label, term) }, label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MusicNovaColors.Accent.copy(alpha = .2f),
                        selectedLabelColor = MusicNovaColors.Accent,
                        labelColor = MusicNovaColors.SecondaryText
                    )
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (query.isBlank()) "Trending on Audius" else "$selectedGenre on Audius", Modifier.weight(1f), color = MusicNovaColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onExplore) { Text("Explore", color = MusicNovaColors.Accent) }
        }
        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = MusicNovaColors.Accent) }
            error != null -> Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error, color = MusicNovaColors.SecondaryText)
                    TextButton(onClick = onSearch) { Text("Try again", color = MusicNovaColors.Accent) }
                }
            }
            else -> LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(tracks) { index, track ->
                    Row(Modifier.fillMaxWidth().clickable { onPlay(index) }.padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Artwork(track.artworkUrl, Modifier.size(54.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(track.title, color = MusicNovaColors.Text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(track.artist, color = MusicNovaColors.SecondaryText, fontSize = 12.sp, maxLines = 1)
                        }
                        Text(formatDuration(track.durationSeconds * 1000L), color = MusicNovaColors.SecondaryText, fontSize = 11.sp)
                        IconButton(onClick = { onPlay(index) }) { Icon(Icons.Default.PlayCircle, "Play", tint = MusicNovaColors.Accent, modifier = Modifier.size(30.dp)) }
                    }
                }
            }
        }
        if (player?.currentMediaItem != null) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onOpenPlayer).background(MusicNovaColors.Surface).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(artworkUrl, Modifier.size(42.dp))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(title, color = MusicNovaColors.Text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(artist, color = MusicNovaColors.SecondaryText, fontSize = 11.sp)
                }
                IconButton(onClick = onTogglePlay) { Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = MusicNovaColors.Accent) }
            }
        }
        NavigationBar(containerColor = MusicNovaColors.Surface) {
            listOf("Home", "Search", "Library", "Platforms", "Settings").forEachIndexed { i, label ->
                NavigationBarItem(
                    selected = selectedTab == i, onClick = { onTab(i) },
                    icon = { Icon(listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic, Icons.Default.Public, Icons.Default.Settings)[i], null) },
                    label = { Text(label) },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = MusicNovaColors.Accent, selectedTextColor = MusicNovaColors.Accent, unselectedIconColor = MusicNovaColors.SecondaryText, unselectedTextColor = MusicNovaColors.SecondaryText, indicatorColor = MusicNovaColors.Accent.copy(alpha = .14f))
                )
            }
        }
    }
}

@Composable
private fun PlatformDirectory(query: String, onQueryChange: (String) -> Unit, onNavigate: (Int) -> Unit, onOpenPlatform: (String) -> Unit) {
    // These are official provider search destinations. MusicNova does not extract or re-host
    // copyrighted streams; playback and downloads remain inside each provider's app/site.
    val platforms = listOf(
        Triple("YouTube", "Official video and music search", "https://www.youtube.com/results?search_query="),
        Triple("YouTube Music", "Official music catalog and lyrics features", "https://music.youtube.com/search?q="),
        Triple("SoundCloud", "Independent artists, remixes and underground rap", "https://soundcloud.com/search?q="),
        Triple("Audiomack", "Hip-hop, mixtapes and eligible free offline tracks", "https://audiomack.com/search/"),
        Triple("Spotify", "Popular releases, playlists and independent artists", "https://open.spotify.com/search/"),
        Triple("JioSaavn", "Indian and regional-language music", "https://www.jiosaavn.com/search/"),
        Triple("Amazon Music", "Official music catalog", "https://music.amazon.in/search/"),
        Triple("Apple Music", "Official music catalog", "https://music.apple.com/in/search?term="),
        Triple("Deezer", "International music catalog", "https://www.deezer.com/search/"),
        Triple("Bandcamp", "Independent artists and direct releases", "https://bandcamp.com/search?q="),
        Triple("Audius", "Independent music playable inside MusicNova", "https://audius.co/search/"),
        Triple("Jamendo", "Independent music with licensing options", "https://www.jamendo.com/search")
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Text("Music platforms", color = MusicNovaColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 22.dp))
        Text("One search. Explore official catalogs across music services.", color = MusicNovaColors.SecondaryText, fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp))
        OutlinedTextField(value = query, onValueChange = onQueryChange, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Song, artist, album, Bhojpuri rap…") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
        Text("Choose a platform", color = MusicNovaColors.Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
        LazyColumn(Modifier.weight(1f).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(platforms) { _, p ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MusicNovaColors.Surface)
                    .clickable { onOpenPlatform(p.third + Uri.encode(query.ifBlank { "new music" })) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MusicNote, null, tint = MusicNovaColors.Accent, modifier = Modifier.size(30.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(p.first, color = MusicNovaColors.Text, fontWeight = FontWeight.Bold)
                        Text(p.second, color = MusicNovaColors.SecondaryText, fontSize = 11.sp)
                    }
                    Icon(Icons.Default.OpenInNew, null, tint = MusicNovaColors.Accent)
                }
            }
        }
        Text("MusicNova only opens official provider searches. Streaming, ads, subscriptions, regional access and downloads are controlled by each service. Downloads are available only where the provider explicitly permits them.", color = MusicNovaColors.SecondaryText, fontSize = 10.sp, modifier = Modifier.padding(vertical = 8.dp))
        NavigationBar(containerColor = MusicNovaColors.Surface) {
            listOf("Home", "Search", "Library", "Platforms", "Settings").forEachIndexed { index, label ->
                NavigationBarItem(selected = index == 3, onClick = { onNavigate(index) },
                    icon = { Icon(listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic, Icons.Default.Public, Icons.Default.Settings)[index], null) },
                    label = { Text(label) })
            }
        }
    }
}
