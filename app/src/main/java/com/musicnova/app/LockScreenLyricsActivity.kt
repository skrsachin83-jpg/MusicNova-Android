package com.musicnova.app
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

class LockScreenLyricsActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  if(android.os.Build.VERSION.SDK_INT>=27)setShowWhenLocked(true)
  setContent{
   val track by CompanionPlaybackState.track.collectAsState()
   var lyrics by remember{mutableStateOf<LyricsResult?>(null)}
   var position by remember{mutableLongStateOf(0L)}
   LaunchedEffect(track?.sessionId,track?.title,track?.artist,track?.durationMs){
    val t=track
    lyrics=if(t==null)null else runCatching{LyricsRepository.load(this@LockScreenLyricsActivity,t.title,t.artist,t.durationMs)}.getOrElse{LyricsResult(emptyList())}
   }
   LaunchedEffect(track){while(track!=null){position=CompanionPlaybackState.estimatedPositionMs(track!!);delay(100L)}}
   val t=track
   if(t==null) androidx.compose.material3.Surface(color=MusicNovaColors.Background){
    androidx.compose.material3.Text("No external music session is playing",color=MusicNovaColors.Text,modifier=Modifier.padding(24.dp))
   } else SyncedLyricsScreen(t.title,t.artist,lyrics,position,MusicNovaColors.Accent){finish()}
  }
 }
}
