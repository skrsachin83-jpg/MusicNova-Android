package com.musicnova.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
fun MusicNovaSettingsScreen(companionEnabled: Boolean, onBack: () -> Unit, onEnableCompanion: () -> Unit, onSetWallpaper: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MusicNovaColors.Background).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = MusicNovaColors.Text)
            }
            Text("Settings", color = MusicNovaColors.Text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MusicNovaColors.Surface).padding(18.dp)) {
            Text("COMPANION MODE", color = MusicNovaColors.Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Text("Show the song playing in another music app, with synced lyrics and album colours. MusicNova reads MediaSession metadata only; it does not read notification text, store notifications, or control the other app's audio.", color = MusicNovaColors.SecondaryText, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
            Text(if (companionEnabled) "Access enabled" else "Access not enabled", color = if (companionEnabled) MusicNovaColors.Accent else MusicNovaColors.SecondaryText, fontSize = 12.sp, modifier = Modifier.padding(bottom = 12.dp))
            Button(onClick = onEnableCompanion, colors = ButtonDefaults.buttonColors(containerColor = MusicNovaColors.Accent, contentColor = Color(0xFF15131A)), modifier = Modifier.fillMaxWidth()) {
                Text(if (companionEnabled) "Notification access settings" else "Enable Companion mode", fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MusicNovaColors.Surface).padding(18.dp)) {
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
    }
}
