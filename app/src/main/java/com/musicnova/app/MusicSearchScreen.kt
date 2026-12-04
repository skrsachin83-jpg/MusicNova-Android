package com.musicnova.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MusicSearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedGenre: String,
    onGenre: (String) -> Unit,
    tracks: List<OnlineTrack>,
    loading: Boolean,
    error: String?,
    loadingMore: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onSearch: () -> Unit,
    onPlay: (Int) -> Unit,
    selectedTab: Int,
    onTab: (Int) -> Unit
) {
    val genres = listOf("Hindi", "Punjabi", "Bollywood", "Rap", "Haryanvi", "Bhojpuri", "English", "Pop", "Rock", "EDM")
    Column(Modifier.fillMaxSize().background(MusicNovaColors.Background)) {
        Text("Search music", color = MusicNovaColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, top = 22.dp, bottom = 14.dp))
        OutlinedTextField(
            value = query, onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            placeholder = { Text("Song, artist or genre…") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = { IconButton(onClick = onSearch) { Icon(Icons.Default.ArrowForward, "Search", tint = MusicNovaColors.Accent) } },
            singleLine = true, shape = RoundedCornerShape(16.dp)
        )
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            genres.forEach { genre ->
                FilterChip(selected = selectedGenre == genre, onClick = { onGenre(genre) }, label = { Text(genre) })
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (query.isBlank()) "Discover music" else "Results", color = MusicNovaColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("Audius + Jamendo + Internet Archive", color = MusicNovaColors.Accent, fontSize = 11.sp)
        }
        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = MusicNovaColors.Accent) }
            error != null -> Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { Text(error, color = MusicNovaColors.SecondaryText) }
            tracks.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(if (selectedGenre.isNotBlank()) "Is category me abhi kam gaane hain" else "No tracks found. Try another search.", color = MusicNovaColors.SecondaryText)
            }
            else -> {
                if (tracks.size < 5 && selectedGenre.isNotBlank()) {
                    Text("Is category me abhi kam gaane hain", color = MusicNovaColors.SecondaryText, fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                }
                LazyColumn(Modifier.weight(1f)) {
                    itemsIndexed(tracks) { index, track ->
                        Row(Modifier.fillMaxWidth().clickable { onPlay(index) }.padding(horizontal = 18.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Artwork(track.artworkUrl, Modifier.size(52.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                                Text(track.title, color = MusicNovaColors.Text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(track.artist, color = MusicNovaColors.SecondaryText, fontSize = 12.sp, maxLines = 1)
                                Text(track.source, color = MusicNovaColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(formatDuration(track.durationSeconds * 1000L), color = MusicNovaColors.SecondaryText, fontSize = 10.sp)
                            IconButton(onClick = { onPlay(index) }) { Icon(Icons.Default.PlayCircle, "Play", tint = MusicNovaColors.Accent) }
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
        }
        NavigationBar(containerColor = MusicNovaColors.Surface) {
            listOf("Home", "Search", "Library", "Profile").forEachIndexed { index, label ->
                NavigationBarItem(selected = selectedTab == index, onClick = { onTab(index) },
                    icon = { Icon(listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic, Icons.Default.Person)[index], null) },
                    label = { Text(label) })
            }
        }
    }
}
