package com.musicnova.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.session.MediaController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpNextSheet(player: MediaController, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MusicNovaColors.Surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Up next", color = MusicNovaColors.Text, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${player.mediaItemCount} tracks", color = MusicNovaColors.SecondaryText)
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close") }
            }
            if (player.mediaItemCount == 0) {
                Text("Queue is empty", color = MusicNovaColors.SecondaryText, modifier = Modifier.padding(20.dp))
            } else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                items((0 until player.mediaItemCount).toList(), key = { index -> "${player.getMediaItemAt(index).mediaId}:$index" }) { index ->
                    val item = player.getMediaItemAt(index)
                    val metadata = item.mediaMetadata
                    val current = index == player.currentMediaItemIndex
                    Row(Modifier.fillMaxWidth().clickable { player.seekToDefaultPosition(index); player.play() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PlayArrow, null, tint = if (current) MusicNovaColors.Accent else MusicNovaColors.SecondaryText)
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(metadata.title?.toString().orEmpty().ifBlank { item.mediaId }, color = if (current) MusicNovaColors.Accent else MusicNovaColors.Text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(metadata.artist?.toString().orEmpty(), color = MusicNovaColors.SecondaryText, maxLines = 1)
                        }
                        IconButton(onClick = { if (index > 0) player.moveMediaItem(index, index - 1) }, enabled = index > 0) {
                            Icon(Icons.Default.KeyboardArrowUp, "Move up", tint = MusicNovaColors.SecondaryText)
                        }
                        IconButton(onClick = { if (index < player.mediaItemCount - 1) player.moveMediaItem(index, index + 1) }, enabled = index < player.mediaItemCount - 1) {
                            Icon(Icons.Default.KeyboardArrowDown, "Move down", tint = MusicNovaColors.SecondaryText)
                        }
                        IconButton(onClick = { player.removeMediaItem(index) }) {
                            Icon(Icons.Default.Delete, "Remove from queue", tint = MusicNovaColors.SecondaryText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistPickerDialog(playlists: List<PlaylistEntity>, onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            if (playlists.isEmpty()) Text("Create a playlist in Library → Collections first.")
            else Column {
                playlists.forEach { playlist ->
                    TextButton(onClick = { onPick(playlist.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(playlist.name, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
