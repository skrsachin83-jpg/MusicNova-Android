package com.musicnova.app
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.media3.session.MediaController
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun UpNextSheet(player:MediaController,onDismiss:()->Unit){ModalBottomSheet(onDismissRequest=onDismiss){Column(Modifier.fillMaxWidth().padding(horizontal=16.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text("Up next",style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f));IconButton(onClick=onDismiss){Icon(Icons.Default.Close,"Close")}};LazyColumn(Modifier.heightIn(max=520.dp)){itemsIndexed((0 until player.mediaItemCount).map{player.getMediaItemAt(it)},key={i,item->"${i}-${item.mediaId}"}){i,item->val title=item.mediaMetadata.title?.toString()?:item.mediaId;val artist=item.mediaMetadata.artist?.toString().orEmpty();Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(if(i==player.currentMediaItemIndex)"▶ $title" else title);Text(artist,style=MaterialTheme.typography.bodySmall)};IconButton(enabled=i>0,onClick={player.moveMediaItem(i,i-1)}){Icon(Icons.Default.KeyboardArrowUp,"Move up")};IconButton(enabled=i<player.mediaItemCount-1,onClick={player.moveMediaItem(i,i+1)}){Icon(Icons.Default.KeyboardArrowDown,"Move down")};IconButton(onClick={player.removeMediaItem(i)}){Icon(Icons.Default.Delete,"Remove")}}}}}}}
