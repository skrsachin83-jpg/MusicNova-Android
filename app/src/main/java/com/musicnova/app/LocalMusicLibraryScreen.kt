package com.musicnova.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

private enum class LibraryTab(val label: String) {
    SONGS("Songs"), ALBUMS("Albums"), ARTISTS("Artists"), FOLDERS("Folders"), COLLECTIONS("Collections")
}

@Composable
fun LocalMusicLibraryScreen(
    permissionGranted: Boolean,
    tracks: List<LocalTrack>,
    loading: Boolean,
    error: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRefresh: () -> Unit,
    onPlayQueue: (List<LocalTrack>, Int) -> Unit,
    onShuffleAll: (List<LocalTrack>) -> Unit,
    favorites: List<FavoriteEntity>,
    recentlyPlayed: List<RecentlyPlayedEntity>,
    playlists: List<PlaylistEntity>,
    selectedPlaylistId: Long?,
    playlistTracks: List<PlaylistTrackEntity>,
    onSelectPlaylist: (Long?) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (PlaylistEntity, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onRemovePlaylistTrack: (Long) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onPlayLibraryItem: (LibraryItem) -> Unit,
    onNavigate: (Int) -> Unit
) {
    var selectedTab by remember { mutableStateOf(LibraryTab.SONGS) }
    var groupFilter by remember { mutableStateOf<String?>(null) }
    val filtered = remember(tracks, query, groupFilter) {
        tracks.filter { track ->
            val matchesQuery = query.isBlank() || listOf(track.title, track.artist, track.album, track.folder)
                .any { it.contains(query, ignoreCase = true) }
            val matchesGroup = groupFilter == null || listOf(track.album, track.artist, track.folder)
                .any { it.equals(groupFilter, ignoreCase = true) }
            matchesQuery && matchesGroup
        }
    }

    Column(Modifier.fillMaxSize().background(MusicNovaColors.Background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(if (selectedTab == LibraryTab.COLLECTIONS) "Your library" else "Your library", color = MusicNovaColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Music stored on this device", color = MusicNovaColors.SecondaryText, fontSize = 12.sp)
            }
            IconButton(onClick = onRefresh, enabled = permissionGranted && !loading) {
                Icon(Icons.Default.Refresh, "Refresh library", tint = MusicNovaColors.Accent)
            }
        }

            ScrollableTabRow(
                selectedTabIndex = LibraryTab.entries.indexOf(selectedTab),
                containerColor = MusicNovaColors.Background,
                contentColor = MusicNovaColors.Accent,
                edgePadding = 12.dp
            ) {
                LibraryTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab; groupFilter = null },
                        text = { Text(tab.label) }
                    )
                }
            }

        if (selectedTab == LibraryTab.COLLECTIONS) {
            PlaylistLibraryScreen(
                favorites = favorites,
                recentlyPlayed = recentlyPlayed,
                playlists = playlists,
                selectedPlaylistId = selectedPlaylistId,
                playlistTracks = playlistTracks,
                onSelectPlaylist = onSelectPlaylist,
                onCreatePlaylist = onCreatePlaylist,
                onRenamePlaylist = onRenamePlaylist,
                onDeletePlaylist = onDeletePlaylist,
                onRemovePlaylistTrack = onRemovePlaylistTrack,
                onRemoveFavorite = onRemoveFavorite,
                onPlay = onPlayLibraryItem
            )
        } else if (!permissionGranted) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                PermissionRationale(onRequestPermission, onOpenAppSettings)
            }
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = { groupFilter = null; onQueryChange(it) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                placeholder = { Text("Search songs, albums, artists, folders") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MusicNovaColors.Text,
                    unfocusedTextColor = MusicNovaColors.Text,
                    focusedBorderColor = MusicNovaColors.Accent,
                    unfocusedBorderColor = MusicNovaColors.SecondaryText
                )
            )
            Button(
                onClick = { onShuffleAll(filtered) },
                enabled = filtered.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MusicNovaColors.Accent, contentColor = MusicNovaColors.Background)
            ) {
                Icon(Icons.Default.Shuffle, null)
                Spacer(Modifier.width(8.dp))
                Text("Shuffle all")
            }
            if (loading) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MusicNovaColors.Accent)
                }
            } else if (error != null) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(22.dp), contentAlignment = Alignment.Center) {
                    Text(error, color = MusicNovaColors.SecondaryText)
                }
            } else if (tracks.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(22.dp), contentAlignment = Alignment.Center) {
                    Text("No music files found on this device.", color = MusicNovaColors.SecondaryText)
                }
            } else {
                when (selectedTab) {
                    LibraryTab.SONGS -> {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (groupFilter == null) "All songs" else "Filtered songs", color = MusicNovaColors.Text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("${filtered.size} tracks", color = MusicNovaColors.SecondaryText, fontSize = 11.sp)
                            if (groupFilter != null) TextButton(onClick = { groupFilter = null }) { Text("Clear") }
                        }
                        LazyColumn(Modifier.weight(1f)) {
                            items(filtered, key = { it.id }) { track ->
                                TrackRow(track) { onPlayQueue(filtered, filtered.indexOf(track)) }
                            }
                        }
                    }
                    LibraryTab.ALBUMS -> {
                        val groups = remember(filtered) { filtered.groupBy { it.album to it.artist }.toList().sortedBy { it.first.first.lowercase() } }
                        LazyColumn(Modifier.weight(1f)) {
                            items(groups, key = { it.first.first + it.first.second }) { (key, songs) ->
                                GroupRow(key.first, key.second, songs.size, songs.firstOrNull()?.artworkUri?.toString()) {
                                    groupFilter = key.first
                                    selectedTab = LibraryTab.SONGS
                                }
                            }
                        }
                    }
                    LibraryTab.ARTISTS -> {
                        val groups = remember(filtered) { filtered.groupBy { it.artist }.toList().sortedBy { it.first.lowercase() } }
                        LazyColumn(Modifier.weight(1f)) {
                            items(groups, key = { it.first }) { (artist, songs) ->
                                GroupRow(artist, "Artist", songs.size, songs.firstOrNull()?.artworkUri?.toString()) {
                                    groupFilter = artist
                                    selectedTab = LibraryTab.SONGS
                                }
                            }
                        }
                    }
                    LibraryTab.FOLDERS -> {
                        val groups = remember(filtered) { filtered.groupBy { it.folder }.toList().sortedBy { it.first.lowercase() } }
                        LazyColumn(Modifier.weight(1f)) {
                            items(groups, key = { it.first }) { (folder, songs) ->
                                GroupRow(folder, "Folder", songs.size, songs.firstOrNull()?.artworkUri?.toString()) {
                                    groupFilter = folder
                                    selectedTab = LibraryTab.SONGS
                                }
                            }
                        }
                    }
                    LibraryTab.COLLECTIONS -> Unit
                }
            }
        }
        NavigationBar(containerColor = MusicNovaColors.Surface) {
            listOf("Home", "Search", "Library", "Profile").forEachIndexed { index, label ->
                NavigationBarItem(
                    selected = index == 2,
                    onClick = { onNavigate(index) },
                    icon = {
                        Icon(
                            listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic, Icons.Default.Person)[index],
                            null
                        )
                    },
                    label = { Text(label) }
                )
            }
        }
    }
}

@Composable
private fun PermissionRationale(onRequest: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.LibraryMusic, null, tint = MusicNovaColors.Accent, modifier = Modifier.size(62.dp))
        Text("Allow access to music", color = MusicNovaColors.Text, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp))
        Text(
            "MusicNova needs audio access to list songs already stored on your device, including their titles, artists, albums, durations and cover art. Your music stays on your device. MusicNova does not upload, download or scrape audio files.",
            color = MusicNovaColors.SecondaryText, fontSize = 13.sp,
            modifier = Modifier.padding(top = 10.dp, bottom = 20.dp)
        )
        Button(onClick = onRequest, colors = ButtonDefaults.buttonColors(containerColor = MusicNovaColors.Accent, contentColor = MusicNovaColors.Background)) {
            Text("Continue")
        }
        TextButton(onClick = onOpenSettings) { Text("Open app settings", color = MusicNovaColors.Accent) }
    }
}

@Composable
private fun TrackRow(track: LocalTrack, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = track.artworkUri,
            contentDescription = "Album art",
            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))
                .background(MusicNovaColors.Surface)
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(track.title, color = MusicNovaColors.Text, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text("${track.artist} • ${track.album}", color = MusicNovaColors.SecondaryText, fontSize = 11.sp, maxLines = 1)
        }
        Text(formatDuration(track.durationMs), color = MusicNovaColors.SecondaryText, fontSize = 11.sp)
        Icon(Icons.Default.PlayCircle, null, tint = MusicNovaColors.Accent, modifier = Modifier.padding(start = 10.dp).size(26.dp))
    }
}

@Composable
private fun GroupRow(title: String, subtitle: String, count: Int, artwork: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = artwork,
            contentDescription = null,
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(MusicNovaColors.Surface)
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, color = MusicNovaColors.Text, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text("$subtitle • $count tracks", color = MusicNovaColors.SecondaryText, fontSize = 11.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = MusicNovaColors.Accent)
    }
}
