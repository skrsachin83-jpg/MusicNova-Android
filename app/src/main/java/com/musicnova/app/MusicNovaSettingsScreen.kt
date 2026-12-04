package com.musicnova.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MusicNovaSettingsScreen(onBack: () -> Unit, onSetWallpaper: () -> Unit, buildInfo: String, onNavigate: (Int) -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MusicNovaColors.Background).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = MusicNovaColors.Text)
            }
            Text("Profile", color = MusicNovaColors.Text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MusicNovaColors.Surface).padding(18.dp)) {
            androidx.compose.foundation.Image(painter = androidx.compose.ui.res.painterResource(R.drawable.ic_launcher_foreground), contentDescription = "MusicNova logo", modifier = Modifier.size(104.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF0B1020)).padding(12.dp).align(Alignment.CenterHorizontally))
            Text("MusicNova", color = MusicNovaColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp))
            Text(buildInfo, color = MusicNovaColors.SecondaryText, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp))
            Text("LIVE WALLPAPER", color = MusicNovaColors.Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Text(
                "Turn your current music into a live wallpaper with blurred album art, album colors and synced lyrics.",
                color = MusicNovaColors.SecondaryText, fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
            )
            Button(
                onClick = onSetWallpaper,
                colors = ButtonDefaults.buttonColors(containerColor = MusicNovaColors.Accent, contentColor = Color(0xFF15131A)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Wallpaper, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Set as wallpaper", fontWeight = FontWeight.Bold)
            }
        }
        NavigationBar(containerColor = MusicNovaColors.Surface) {
            listOf("Home", "Search", "Library", "Profile").forEachIndexed { index, label ->
                NavigationBarItem(
                    selected = index == 3,
                    onClick = { onNavigate(index) },
                    icon = { Icon(listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic, Icons.Default.Person)[index], null) },
                    label = { Text(label) }
                )
            }
        }
    }
}
