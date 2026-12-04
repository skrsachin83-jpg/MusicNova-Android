package com.musicnova.app
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
@Composable
fun OnlineLibraryScreen(dao:MusicLibraryDao,currentTrack:OnlineTrack?,onPlay:(String,String)->Unit,onNavigate:(Int)->Unit){
 val scope=rememberCoroutineScope();val favorites by dao.favorites().collectAsState(initial=emptyList());val recent by dao.recentlyPlayed().collectAsState(initial=emptyList());val playlists by dao.playlists().collectAsState(initial=emptyList())
 var selectedPlaylist by remember{mutableStateOf<Long?>(null)}
 val selectedTracks by (selectedPlaylist?.let{dao.playlistTracks(it)}?:flowOf(emptyList())).collectAsState(initial=emptyList())
 var showCreate by remember{mutableStateOf(false)};var editId by remember{mutableStateOf<Long?>(null)};var name by remember{mutableStateOf("")}
 Column(Modifier.fillMaxSize()){
  Row(Modifier.fillMaxWidth().padding(20.dp),verticalAlignment=Alignment.CenterVertically){Text("Your Library",style=MaterialTheme.typography.headlineMedium,modifier=Modifier.weight(1f));IconButton(onClick={name="";editId=null;showCreate=true}){Icon(Icons.Default.Add,"Create playlist")}}
  if(selectedPlaylist==null) LazyColumn(Modifier.weight(1f)){
   item{Text("Favorites · ${favorites.size}",style=MaterialTheme.typography.titleLarge,modifier=Modifier.padding(20.dp))}
   items(favorites,key={it.trackKey}){t->LibraryTrackRow(t.title,t.artist){onPlay(t.source,t.sourceId)}}
   item{Text("Playlists · ${playlists.size}",style=MaterialTheme.typography.titleLarge,modifier=Modifier.padding(20.dp))}
   items(playlists,key={it.id}){p->Row(Modifier.fillMaxWidth().clickable{selectedPlaylist=p.id}.padding(horizontal=20.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){Text(p.name,Modifier.weight(1f));IconButton(onClick={name=p.name;editId=p.id;showCreate=true}){Icon(Icons.Default.Edit,"Rename")};IconButton(onClick={scope.launch{dao.deletePlaylist(p.id)}}){Icon(Icons.Default.Delete,"Delete")}}}
   item{Text("Recently Played · last 100",style=MaterialTheme.typography.titleLarge,modifier=Modifier.padding(20.dp))}
   items(recent,key={it.id}){t->LibraryTrackRow(t.title,t.artist){onPlay(t.source,t.sourceId)}}
  } else {
   val p=playlists.firstOrNull{it.id==selectedPlaylist}
   Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){TextButton(onClick={selectedPlaylist=null}){Text("← Library")};Text(p?.name?:"Playlist",style=MaterialTheme.typography.titleLarge)}
   if(currentTrack!=null) Button(onClick={val src=currentTrack.source.lowercase().replace(" ","");val sid=currentTrack.id.substringAfter(':',currentTrack.id);scope.launch{dao.addPlaylistTrack(PlaylistTrackEntity(playlistId=selectedPlaylist!!,source=src,sourceId=sid))}},modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp)){Text("Add currently playing track")}
   LazyColumn(Modifier.weight(1f)){items(selectedTracks,key={it.id}){t->Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically){Text("${t.source} · ${t.sourceId}",Modifier.weight(1f));IconButton(onClick={scope.launch{dao.removePlaylistTrack(t.playlistId,t.source,t.sourceId)}}){Icon(Icons.Default.Delete,"Remove")}}}}
  }
  NavigationBar{listOf("Home","Search","Library","Profile").forEachIndexed{i,label->NavigationBarItem(selected=i==2,onClick={onNavigate(i)},icon={Text(listOf("⌂","⌕","♫","●")[i])},label={Text(label)})}}
 }
 if(showCreate) AlertDialog(onDismissRequest={showCreate=false},title={Text(if(editId==null)"Create playlist" else "Rename playlist")},text={OutlinedTextField(value=name,onValueChange={name=it},label={Text("Playlist name")},singleLine=true)},confirmButton={TextButton(onClick{val clean=name.trim();if(clean.isNotEmpty())scope.launch{if(editId==null)dao.savePlaylist(PlaylistEntity(name=clean)) else dao.renamePlaylist(editId!!,clean)};showCreate=false}){Text("Save")}},dismissButton={TextButton(onClick={showCreate=false}){Text("Cancel")}})
}
@Composable private fun LibraryTrackRow(title:String,artist:String,onClick:()->Unit){Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(horizontal=20.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(title);Text(artist,style=MaterialTheme.typography.bodySmall)};TextButton(onClick=onClick){Text("Play")}}}
