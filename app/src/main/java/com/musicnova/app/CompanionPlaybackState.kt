package com.musicnova.app
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CompanionTrack(val sessionId:String,val packageName:String,val title:String,val artist:String,val album:String?,val artworkUri:String?,val durationMs:Long,val positionMs:Long,val playbackState:Int,val playbackSpeed:Float,val lastPositionUpdateTimeMs:Long) {
    val isPlaying:Boolean get()=playbackState==android.media.session.PlaybackState.STATE_PLAYING
}
object CompanionPlaybackState {
    private val mutableTrack=MutableStateFlow<CompanionTrack?>(null)
    val track:StateFlow<CompanionTrack?> = mutableTrack.asStateFlow()
    fun publish(value:CompanionTrack){mutableTrack.value=value}
    fun clear(sessionId:String?=null){if(sessionId==null||mutableTrack.value?.sessionId==sessionId)mutableTrack.value=null}
    fun estimatedPositionMs(value:CompanionTrack,nowElapsedRealtimeMs:Long=SystemClock.elapsedRealtime()):Long {
        val elapsed=(nowElapsedRealtimeMs-value.lastPositionUpdateTimeMs).coerceAtLeast(0L)
        val delta=if(value.isPlaying)(elapsed*value.playbackSpeed.coerceAtLeast(0f)).toLong() else 0L
        val estimate=(value.positionMs+delta).coerceAtLeast(0L)
        return if(value.durationMs>0L) estimate.coerceAtMost(value.durationMs) else estimate
    }
    fun isListenerEnabled(context:Context):Boolean {
        val component=ComponentName(context,CompanionNotificationListenerService::class.java)
        val raw=Settings.Secure.getString(context.contentResolver,"enabled_notification_listeners").orEmpty()
        return raw.split(':').any{it.equals(component.flattenToString(),true)}
    }
}
