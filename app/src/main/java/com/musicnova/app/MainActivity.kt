package com.musicnova.app

import android.content.ComponentName
import android.content.ContentObserver
import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.provider.Settings
import android.provider.MediaStore
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var controller by mutableStateOf<MediaController?>(null)
    private var controllerFuture: ListenableFuture<MediaController>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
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
fun Artwork(url: String?, modifier: Modifier = Modifier) {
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
    val database = remember { MusicLibraryDatabase.get(context) }
    val dao = remember { database.musicLibraryDao() }
    val favorites by dao.observeFavorites().collectAsState(initial = emptyList())
    val recentlyPlayed by dao.observeRecentlyPlayed().collectAsState(initial = emptyList())
    val playlists by dao.observePlaylists().collectAsState(initial = emptyList())
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    val playlistTracksFlow = remember(selectedPlaylistId) { selectedPlaylistId?.let { dao.observePlaylistTracks(it) } ?: flowOf(emptyList<PlaylistTrackEntity>()) }
    val playlistTracks by playlistTracksFlow.collectAsState(initial = emptyList())
    var showQueueSheet by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var playbackMessage by remember { mutableStateOf<String?>(null) }
    var tracks by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var audiusOffset by remember { mutableIntStateOf(0) }
    var jamendoOffset by remember { mutableIntStateOf(0) }
    var catalogQuery by remember { mutableStateOf<String?>(null) }
    var hasMoreCatalog by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var catalogGeneration by remember { mutableIntStateOf(0) }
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
        playbackMessage = null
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

    DisposableEffect(localPermissionGranted) {
        if (!localPermissionGranted) return@DisposableEffect onDispose { }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            private var refreshJob: kotlinx.coroutines.Job? = null
            override fun onChange(selfChange: Boolean) {
                refreshJob?.cancel()
                refreshJob = scope.launch {
                    delay(450L)
                    refreshLocalLibrary()
                }
            }
        }
        context.contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }

    fun loadMusic(search: String? = null) {
        catalogGeneration += 1
        val generation = catalogGeneration
        scope.launch {
            loading = true
            loadingMore = false
            error = null
            catalogQuery = search?.takeIf { it.isNotBlank() }
            audiusOffset = 0
            jamendoOffset = 0
            hasMoreCatalog = true
            try {
                val audius = runCatching {
                    if (catalogQuery == null) AudiusRepository.trending(0) else AudiusRepository.search(catalogQuery!!, 0)
                }
                val jamendo = runCatching {
                    if (catalogQuery == null) JamendoRepository.trending(0) else JamendoRepository.search(catalogQuery!!, 0)
                }
                if (generation != catalogGeneration) return@launch
                val a = audius.getOrNull()
                val j = jamendo.getOrNull()
                tracks = ((a?.tracks ?: emptyList()) + (j?.tracks ?: emptyList())).distinctBy { it.id }
                audiusOffset = a?.nextOffset ?: 0
                jamendoOffset = j?.nextOffset ?: 0
                hasMoreCatalog = (a?.hasMore == true) || (j?.hasMore == true)
                if (tracks.isEmpty()) {
                    error = if (audius.isFailure && jamendo.isFailure)
                        "Music catalog is temporarily unavailable. Check your internet and try again."
                    else if (catalogQuery != null) "Is category me abhi gaane nahi mile"
                    else "No playable tracks found."
                }
            } finally {
                if (generation == catalogGeneration) loading = false
            }
        }
    }

    fun loadMoreMusic() {
        if (loading || loadingMore || !hasMoreCatalog) return
        val generation = catalogGeneration
        scope.launch {
            loadingMore = true
            try {
                val audius = runCatching {
                    if (catalogQuery == null) AudiusRepository.trending(audiusOffset)
                    else AudiusRepository.search(catalogQuery!!, audiusOffset)
                }
                val jamendo = runCatching {
                    if (catalogQuery == null) JamendoRepository.trending(jamendoOffset)
                    else JamendoRepository.search(catalogQuery!!, jamendoOffset)
                }
                if (generation != catalogGeneration) return@launch
                val a = audius.getOrNull()
                val j = jamendo.getOrNull()
                val next = (a?.tracks ?: emptyList()) + (j?.tracks ?: emptyList())
                tracks = (tracks + next).distinctBy { it.id }
                if (a != null) audiusOffset = a.nextOffset
                if (j != null) jamendoOffset = j.nextOffset
                hasMoreCatalog = (a?.hasMore == true) || (j?.hasMore == true)
                if (next.isEmpty() && a == null && j == null) {
                    error = "More music could not be loaded. Check your connection and try again."
                }
            } finally {
                if (generation == catalogGeneration) loadingMore = false
            }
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

    fun currentLibraryItem(): LibraryItem? {
        val item = player?.currentMediaItem ?: return null
        val id = item.mediaId
        val uri = item.localConfiguration?.uri?.toString()
        val source = when { id.startsWith("audius:") -> "Audius"; id.startsWith("jamendo:") -> "Jamendo"; else -> "Local" }
        val sourceId = when { id.startsWith("audius:") -> id.removePrefix("audius:"); id.startsWith("jamendo:") -> id.removePrefix("jamendo:"); else -> uri ?: id.removePrefix("local:") }
        val key = source + ":" + sourceId
        val metadata = item.mediaMetadata
        return LibraryItem(key, source, sourceId, if (source == "Local") sourceId else null, metadata.title?.toString().orEmpty().ifBlank { title }, metadata.artist?.toString().orEmpty().ifBlank { artist }, metadata.artworkUri?.toString() ?: artworkUrl, player?.duration?.takeIf { it > 0L } ?: duration)
    }

    fun updateLikeState(trackTitle: String, trackArtist: String) {
        val item = currentLibraryItem()
        val legacyLiked = context.getSharedPreferences("musicnova_likes", 0).getBoolean("like_" + (trackTitle + "_" + trackArtist).hashCode(), false)
        if (item != null) scope.launch {
            val saved = dao.isFavorite(item.mediaKey)
            if (legacyLiked && !saved) dao.saveFavorite(FavoriteEntity(item.mediaKey, item.source, item.sourceId, item.contentUri, item.title, item.artist, item.artworkUri, item.durationMs))
            liked = saved || legacyLiked
        } else liked = legacyLiked
    }

    fun toggleLike() {
        val next = !liked
        liked = next
        context.getSharedPreferences("musicnova_likes", 0).edit().putBoolean("like_" + (title + "_" + artist).hashCode(), next).apply()
        currentLibraryItem()?.let { item -> scope.launch {
            if (next) dao.saveFavorite(FavoriteEntity(item.mediaKey, item.source, item.sourceId, item.contentUri, item.title, item.artist, item.artworkUri, item.durationMs))
            else dao.removeFavorite(item.mediaKey)
        } }
    }

    fun addCurrentToPlaylist(playlistId: Long) {
        val item = currentLibraryItem() ?: return
        scope.launch {
            dao.addPlaylistTrack(PlaylistTrackEntity(playlistId = playlistId, source = item.source, sourceId = item.sourceId, contentUri = item.contentUri, title = item.title, artist = item.artist, artworkUri = item.artworkUri, durationMs = item.durationMs, position = playlistTracks.size))
            showPlaylistPicker = false
        }
    }

    fun playLibraryItem(item: LibraryItem) {
        scope.launch {
            val uri = when (item.source.lowercase()) {
                "local" -> item.contentUri ?: item.sourceId
                "audius" -> AudiusRepository.streamUrl(item.sourceId)
                "jamendo" -> JamendoRepository.streamUrl(item.sourceId)
                else -> null
            }
            if (uri.isNullOrBlank()) { playbackMessage = "This track is unavailable right now. Check your internet connection."; return@launch }
            val mediaId = if (item.source.equals("Local", true)) "local:" + uri else item.source.lowercase() + ":" + item.sourceId
            val mediaItem = MediaItem.Builder().setMediaId(mediaId).setUri(Uri.parse(uri))
                .setMediaMetadata(MediaMetadata.Builder().setTitle(item.title).setArtist(item.artist).setArtworkUri(item.artworkUri?.let(Uri::parse)).build()).build()
            player?.setMediaItem(mediaItem); player?.prepare(); player?.play()
            playbackMessage = null; title = item.title; artist = item.artist; artworkUrl = item.artworkUri; currentMediaId = mediaItem.mediaId; duration = item.durationMs
            updateLikeState(title, artist); fullPlayer = true
        }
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
        playbackMessage = null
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
    LaunchedEffect(player) {
        while (true) {
            player?.let { p ->
                position = p.currentPosition.coerceAtLeast(0L)
                duration = p.duration.takeIf { it > 0L } ?: duration
                playing = p.isPlaying
                shuffleEnabled = p.shuffleModeEnabled
                repeatEnabled = p.repeatMode != Player.REPEAT_MODE_OFF
                playbackMessage = if (p.playerError != null) "Playback failed. Check your connection; unavailable tracks are skipped automatically." else if (p.isPlaying) null else playbackMessage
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
            currentLibraryItem()?.let { item ->
                dao.recordRecentlyPlayed(RecentlyPlayedEntity(
                    mediaKey = item.mediaKey, source = item.source, sourceId = item.sourceId,
                    contentUri = item.contentUri, title = item.title, artist = item.artist,
                    artworkUri = item.artworkUri, durationMs = item.durationMs
                ))
                dao.trimRecentlyPlayed()
            }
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
            Box(Modifier.fillMaxSize()) {
            when {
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
                    onQueue = { showQueueSheet = true },
                    onAddToPlaylist = { showPlaylistPicker = true },
                    playbackMessage = playbackMessage,
                    onBack = { fullPlayer = false }
                )
                selectedTab == 1 -> MusicSearchScreen(
                    query = query, onQueryChange = { query = it }, selectedGenre = selectedGenre,
                    onGenre = { genre -> selectedGenre = genre; query = genre; loadMusic(genre) },
                    tracks = tracks, loading = loading, error = error,
                    loadingMore = loadingMore, hasMore = hasMoreCatalog,
                    onLoadMore = ::loadMoreMusic,
                    onSearch = { loadMusic(query) }, onPlay = ::playTrack,
                    selectedTab = selectedTab, onTab = { selectedTab = it }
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
                    favorites = favorites,
                    recentlyPlayed = recentlyPlayed,
                    playlists = playlists,
                    selectedPlaylistId = selectedPlaylistId,
                    playlistTracks = playlistTracks,
                    onSelectPlaylist = { selectedPlaylistId = it },
                    onCreatePlaylist = { name -> scope.launch { dao.createPlaylist(PlaylistEntity(name = name)) } },
                    onRenamePlaylist = { playlist, name -> scope.launch { dao.renamePlaylist(playlist.copy(name = name, updatedAt = System.currentTimeMillis())) } },
                    onDeletePlaylist = { id -> scope.launch { dao.deletePlaylist(id); if (selectedPlaylistId == id) selectedPlaylistId = null } },
                    onRemovePlaylistTrack = { id -> selectedPlaylistId?.let { playlistId -> scope.launch { dao.removePlaylistTrack(playlistId, id) } } },
                    onRemoveFavorite = { key -> scope.launch { dao.removeFavorite(key) } },
                    onPlayLibraryItem = ::playLibraryItem,
                    onNavigate = { selectedTab = it }
                )
                selectedTab == 3 -> MusicNovaSettingsScreen(
                    onBack = { selectedTab = 0 },
                    buildInfo = "Build: " + BuildConfig.VERSION_NAME + " (" + BuildConfig.GIT_SHA + ")",
                    onNavigate = { selectedTab = it },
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
                    loadingMore = loadingMore, hasMore = hasMoreCatalog, onLoadMore = ::loadMoreMusic,
                    onGenre = { label, term -> selectedGenre = label; query = term; selectedTab = 1; loadMusic(term.ifBlank { null }) },
                    onExplore = { query = ""; selectedGenre = "For You"; loadMusic() },
                    onPlay = ::playTrack, onTab = { selectedTab = it },
                    onOpenPlayer = { fullPlayer = true },
                    onTogglePlay = { if (playing) player?.pause() else player?.play() },
                )
            }
            if (showQueueSheet && player != null) UpNextSheet(player, onDismiss = { showQueueSheet = false })
            if (showPlaylistPicker) PlaylistPickerDialog(playlists, onDismiss = { showPlaylistPicker = false }, onPick = ::addCurrentToPlaylist)
            }
        }
    }
}

@Composable
private fun HomeScreen(
    tracks: List<OnlineTrack>, query: String, selectedGenre: String, loading: Boolean, error: String?,
    player: MediaController?, title: String, artist: String, artworkUrl: String?, playing: Boolean,
    selectedTab: Int, onQueryChange: (String) -> Unit, onSearch: () -> Unit,
    loadingMore: Boolean, hasMore: Boolean, onLoadMore: () -> Unit,
    onGenre: (String, String) -> Unit, onExplore: () -> Unit, onPlay: (Int) -> Unit,
    onTab: (Int) -> Unit, onOpenPlayer: () -> Unit, onTogglePlay: () -> Unit,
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
            Image(painter = painterResource(R.drawable.ic_launcher_foreground), contentDescription = "MusicNova logo", modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF0B1020)), contentScale = ContentScale.Fit)
            Spacer(Modifier.width(8.dp))
            Text("Music", color = MusicNovaColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Nova", color = MusicNovaColors.Accent, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.Wifi, "Online", tint = MusicNovaColors.Accent)
        }
        Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF101A2B), Color(0xFF252044), Color(0xFF11131D))))
            .padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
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
            Text(if (query.isBlank()) "Discover independent music" else "$selectedGenre", Modifier.weight(1f), color = MusicNovaColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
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
                            Text(track.source, color = MusicNovaColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(formatDuration(track.durationSeconds * 1000L), color = MusicNovaColors.SecondaryText, fontSize = 11.sp)
                        IconButton(onClick = { onPlay(index) }) { Icon(Icons.Default.PlayCircle, "Play", tint = MusicNovaColors.Accent, modifier = Modifier.size(30.dp)) }
                    }
                }
                item {
                    if (hasMore || loadingMore) {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            Button(onClick = onLoadMore, enabled = !loadingMore, colors = ButtonDefaults.buttonColors(containerColor = MusicNovaColors.Accent)) {
                                if (loadingMore) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MusicNovaColors.Background)
                                else Text("Load more (up to 150)", color = MusicNovaColors.Background)
                            }
                        }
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
            listOf("Home", "Search", "Library", "Profile").forEachIndexed { i, label ->
                NavigationBarItem(
                    selected = selectedTab == i, onClick = { onTab(i) },
                    icon = { Icon(listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic, Icons.Default.Person)[i], null) },
                    label = { Text(label) },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = MusicNovaColors.Accent, selectedTextColor = MusicNovaColors.Accent, unselectedIconColor = MusicNovaColors.SecondaryText, unselectedTextColor = MusicNovaColors.SecondaryText, indicatorColor = MusicNovaColors.Accent.copy(alpha = .14f))
                )
            }
        }
    }
}

