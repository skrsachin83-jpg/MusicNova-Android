package com.musicnova.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class LibraryItem(
    val mediaKey: String,
    val source: String,
    val sourceId: String,
    val contentUri: String?,
    val title: String,
    val artist: String,
    val artworkUri: String?,
    val durationMs: Long
)

@Composable
fun PlaylistLibraryScreen(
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
    onPlay: (LibraryItem) -> Unit
) {
    var createDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PlaylistEntity?>(null) }
    var name by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        if (selectedPlaylistId != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSelectPlaylist(null) }) { Icon(Icons.Default.ArrowBack, "Back") }
                Text(playlists.firstOrNull { it.id == selectedPlaylistId }?.name ?: "Playlist", color = MusicNovaColors.Text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            if (playlistTracks.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("This playlist is empty. Play a track and use Add to playlist from Now Playing.", color = MusicNovaColors.SecondaryText)
                }
            } else LazyColumn(Modifier.weight(1f)) {
                items(playlistTracks, key = { it.id }) { track ->
                    LibraryItemRow(
                        item = LibraryItem("${track.source}:${track.sourceId}", track.source, track.sourceId, track.contentUri, track.title, track.artist, track.artworkUri, track.durationMs),
                        trailing = {
                            TextButton(onClick = { onRemovePlaylistTrack(track.id) }) { Text("Remove", color = MusicNovaColors.Accent) }
                        },
                        onClick = {
                            onPlay(LibraryItem("${track.source}:${track.sourceId}", track.source, track.sourceId, track.contentUri, track.title, track.artist, track.artworkUri, track.durationMs))
                        }
                    )
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Your collections", color = MusicNovaColors.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Favorites • Recently played • Playlists", color = MusicNovaColors.SecondaryText, fontSize = 12.sp)
                }
                FilledTonalButton(onClick = { name = ""; createDialog = true }) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
            LazyColumn(Modifier.weight(1f)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Favorite, null, tint = MusicNovaColors.Accent)
                        Text("Favorites", color = MusicNovaColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
                    }
                }
                if (favorites.isEmpty()) item { EmptyCollection("Liked tracks appear here.") }
                items(favorites, key = { it.mediaKey }) { item ->
                    LibraryItemRow(
                        LibraryItem(item.mediaKey, item.source, item.sourceId, item.contentUri, item.title, item.artist, item.artworkUri, item.durationMs),
                        trailing = { TextButton(onClick = { onRemoveFavorite(item.mediaKey) }) { Text("Remove", color = MusicNovaColors.Accent) } },
                        onClick = { onPlay(LibraryItem(item.mediaKey, item.source, item.sourceId, item.contentUri, item.title, item.artist, item.artworkUri, item.durationMs)) }
                    )
                }
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.History, null, tint = MusicNovaColors.Accent)
                        Text("Recently played", color = MusicNovaColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
                    }
                }
                if (recentlyPlayed.isEmpty()) item { EmptyCollection("Tracks you play will appear here (up to 100).") }
                items(recentlyPlayed, key = { it.mediaKey }) { item ->
                    LibraryItemRow(
                        LibraryItem(item.mediaKey, item.source, item.sourceId, item.contentUri, item.title, item.artist, item.artworkUri, item.durationMs),
                        onClick = { onPlay(LibraryItem(item.mediaKey, item.source, item.sourceId, item.contentUri, item.title, item.artist, item.artworkUri, item.durationMs)) }
                    )
                }
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LibraryMusic, null, tint = MusicNovaColors.Accent)
                        Text("Playlists", color = MusicNovaColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
                    }
                }
                if (playlists.isEmpty()) item { EmptyCollection("Create a playlist, then add the current Audius, Jamendo or local track from Now Playing.") }
                items(playlists, key = { it.id }) { playlist ->
                    Row(Modifier.fillMaxWidth().clickable { onSelectPlaylist(playlist.id) }.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LibraryMusic, null, tint = MusicNovaColors.Accent, modifier = Modifier.size(42.dp))
                        Text(playlist.name, color = MusicNovaColors.Text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                        IconButton(onClick = { name = playlist.name; renameTarget = playlist }) { Icon(Icons.Default.Edit, "Rename", tint = MusicNovaColors.SecondaryText) }
                        IconButton(onClick = { onDeletePlaylist(playlist.id) }) { Icon(Icons.Default.Delete, "Delete", tint = MusicNovaColors.SecondaryText) }
                    }
                }
            }
        }
    }

    if (createDialog) {
        AlertDialog(
            onDismissRequest = { createDialog = false },
            title = { Text("Create playlist") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Playlist name") }) },
            confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onCreatePlaylist(name.trim()); createDialog = false }) { Text("Create") } },
            dismissButton = { TextButton(onClick = { createDialog = false }) { Text("Cancel") } }
        )
    }
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename playlist") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Playlist name") }) },
            confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onRenamePlaylist(target, name.trim()); renameTarget = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LibraryItemRow(item: LibraryItem, trailing: @Composable () -> Unit = {}, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Artwork(item.artworkUri, Modifier.size(48.dp))
        Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
            Text(item.title, color = MusicNovaColors.Text, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text("${item.artist} • ${item.source}", color = MusicNovaColors.SecondaryText, fontSize = 11.sp, maxLines = 1)
        }
        Text(formatDuration(item.durationMs), color = MusicNovaColors.SecondaryText, fontSize = 10.sp)
        trailing()
        Icon(Icons.Default.PlayArrow, null, tint = MusicNovaColors.Accent)
    }
}

@Composable
private fun EmptyCollection(message: String) {
    Text(message, color = MusicNovaColors.SecondaryText, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp))
}
