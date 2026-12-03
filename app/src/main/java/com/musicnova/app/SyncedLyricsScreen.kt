package com.musicnova.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun SyncedLyricsScreen(
    title: String,
    artist: String,
    lyrics: LyricsResult?,
    positionMs: Long,
    highlightColor: Color,
    onBack: () -> Unit
) {
    val lines = lyrics?.lines.orEmpty()
    val currentIndex = remember(lines, positionMs, lyrics?.isSynced) {
        if (lines.isEmpty() || lyrics?.isSynced != true) -1 else {
            var low = 0
            var high = lines.lastIndex
            var result = -1
            while (low <= high) {
                val mid = (low + high) ushr 1
                if (lines[mid].timeMs <= positionMs) {
                    result = mid
                    low = mid + 1
                } else high = mid - 1
            }
            result
        }
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val lyricSize = androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(25) }

    LaunchedEffect(currentIndex) {
        if (currentIndex >= 0) {
            scope.launch { listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0)) }
        }
    }

    Surface(Modifier.fillMaxSize(), color = MusicNovaColors.Background) {
        Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = MusicNovaColors.Text) }
                Column(Modifier.weight(1f)) {
                    Text("LYRICS", color = MusicNovaColors.Text, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Synced lyrics", color = MusicNovaColors.SecondaryText, fontSize = 12.sp)
                }
                IconButton(onClick = { lyricSize.intValue = (lyricSize.intValue - 2).coerceAtLeast(16) }) {
                    Icon(Icons.Default.TextDecrease, "Decrease text size", tint = MusicNovaColors.Text)
                }
                IconButton(onClick = { lyricSize.intValue = (lyricSize.intValue + 2).coerceAtMost(38) }) {
                    Icon(Icons.Default.TextIncrease, "Increase text size", tint = MusicNovaColors.Text)
                }
            }
            Text(title, color = MusicNovaColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = SpaceGrotesk, maxLines = 1)
            Text(artist, color = MusicNovaColors.SecondaryText, fontSize = 14.sp, modifier = Modifier.padding(top = 3.dp, bottom = 18.dp))
            if (lines.isNotEmpty() && lyrics?.isSynced == false) {
                Text("Unsynced lyrics", color = MusicNovaColors.SecondaryText, fontSize = 11.sp, modifier = Modifier.padding(bottom = 10.dp))
            }
            if (lines.isEmpty()) {
                Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                    Text("Lyrics not available", color = MusicNovaColors.SecondaryText, fontSize = 18.sp)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 42.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    itemsIndexed(lines) { index, line ->
                        Text(
                            line.text,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (index == currentIndex) highlightColor.copy(alpha = .16f) else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            color = if (index == currentIndex) highlightColor else MusicNovaColors.SecondaryText,
                            fontSize = lyricSize.intValue.sp,
                            fontWeight = if (index == currentIndex) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = NotoSansDevanagari,
                            textAlign = TextAlign.Center,
                            lineHeight = (lyricSize.intValue + 10).sp
                        )
                    }
                }
            }
            Text("Lyrics: LRCLIB", color = MusicNovaColors.SecondaryText, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 14.dp))
        }
    }
}

@Composable
fun LyricsPreviewCard(
    lyrics: LyricsResult?,
    positionMs: Long,
    accent: Color,
    onClick: () -> Unit
) {
    val lines = lyrics?.lines.orEmpty()
    val currentIndex = lines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    val preview = if (lines.isEmpty()) listOf("Lyrics not available") else {
        val start = if (lyrics?.isSynced == true) currentIndex else 0
        (start until (start + 3).coerceAtMost(lines.size)).map { lines[it].text }
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(MusicNovaColors.Surface).clickable(onClick = onClick).padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("LYRICS PREVIEW", color = MusicNovaColors.SecondaryText, fontSize = 10.sp, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
            Text("VIEW ALL  ›", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        preview.forEachIndexed { index, line ->
            Text(
                line,
                color = if (index == 0 && lines.isNotEmpty() && lyrics?.isSynced == true) accent else MusicNovaColors.Text.copy(alpha = .78f),
                fontSize = 14.sp,
                maxLines = 1,
                modifier = Modifier.padding(vertical = 3.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}
