package com.musicnova.app
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import androidx.palette.graphics.Palette
import kotlinx.coroutines.*
import java.io.File
import java.io.FileOutputStream

/** Reads active MediaSession metadata only; notification content is never inspected. */
class CompanionNotificationListenerService:NotificationListenerService(){
 private val handler=Handler(Looper.getMainLooper())
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
 private var pollJob:Job?=null
 private var manager:MediaSessionManager?=null
 private var sessionsListener:MediaSessionManager.OnActiveSessionsChangedListener?=null
 private val controllers=linkedMapOf<String,MediaController>()
 private val callbacks=linkedMapOf<String,MediaController.Callback>()
 private var selectedId:String?=null
 private var activeTrackKey:String?=null
 private var cachedArtworkKey:String?=null
 private var cachedArtworkUri:String?=null
 private var lyricLines:List<LyricLine> = emptyList()
 private var lyricsFor:String?=null
 private var lyricJob:Job?=null

 override fun onListenerConnected(){
  super.onListenerConnected()
  val m=getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
  manager=m
  val component=ComponentName(this,CompanionNotificationListenerService::class.java)
  val listener=MediaSessionManager.OnActiveSessionsChangedListener{updateSessions(it.orEmpty())}
  sessionsListener=listener
  runCatching{m.addOnActiveSessionsChangedListener(listener,component,handler);updateSessions(m.getActiveSessions(component))}
  pollJob?.cancel()
  pollJob=scope.launch{while(isActive){publishCurrent();delay(250L)}}
 }
 private fun updateSessions(list:List<MediaController>){
  val external=list.filter{it.packageName!=packageName}
  val ids=external.map{it.sessionToken.toString()}.toSet()
  controllers.keys.toList().filter{it !in ids}.forEach(::removeController)
  external.forEach{c->
   val id=c.sessionToken.toString()
   if(!controllers.containsKey(id)){
    controllers[id]=c
    val cb=object:MediaController.Callback(){
     override fun onMetadataChanged(metadata:MediaMetadata?){publishCurrent()}
     override fun onPlaybackStateChanged(state:PlaybackState?){publishCurrent()}
     override fun onSessionDestroyed(){removeController(id);publishCurrent()}
    }
    callbacks[id]=cb
    runCatching{c.registerCallback(cb,handler)}
   }
  }
  publishCurrent()
 }
 private fun removeController(id:String){
  val c=controllers.remove(id);val cb=callbacks.remove(id)
  if(c!=null&&cb!=null)runCatching{c.unregisterCallback(cb)}
  if(selectedId==id){selectedId=null;activeTrackKey=null;lyricJob?.cancel();lyricsFor=null;lyricLines=emptyList();CompanionPlaybackState.clear(id)}
 }
 private fun publishCurrent(){
  val candidate=controllers.entries.firstOrNull{(_,c)->
   c.playbackState?.state==PlaybackState.STATE_PLAYING &&
    !c.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
  }
  if(candidate==null){
   selectedId=null;activeTrackKey=null;lyricsFor=null;lyricLines=emptyList();lyricJob?.cancel()
   CompanionPlaybackState.clear()
   return
  }
  val(id,c)=candidate
  val md=c.metadata?:return
  val ps=c.playbackState?:return
  val title=md.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
  val artist=md.getString(MediaMetadata.METADATA_KEY_ARTIST)?:md.getString(MediaMetadata.METADATA_KEY_AUTHOR).orEmpty()
  val album=md.getString(MediaMetadata.METADATA_KEY_ALBUM)
  val duration=md.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
  val artUri=md.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)?:md.getString(MediaMetadata.METADATA_KEY_ART_URI)
  val trackKey="$id|$title|$artist|$duration"
  val artBitmap=if(artUri.isNullOrBlank() && cachedArtworkKey!=trackKey) md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)?:md.getBitmap(MediaMetadata.METADATA_KEY_ART) else null
  if(artBitmap!=null){cachedArtworkUri=cacheArtwork(artBitmap,id);cachedArtworkKey=trackKey}
  val art=artUri?:if(cachedArtworkKey==trackKey)cachedArtworkUri else null
  val track=CompanionTrack(id,c.packageName,title,artist,album,art,duration,ps.position.coerceAtLeast(0L),ps.state,ps.playbackSpeed,ps.lastPositionUpdateTime.takeIf{it>0L}?:SystemClock.elapsedRealtime())
  val changed=selectedId!=id || activeTrackKey!=trackKey
  selectedId=id
  CompanionPlaybackState.publish(track)
  if(changed || lyricsFor!=trackKey){
   activeTrackKey=trackKey
   lyricsFor=trackKey;lyricLines=emptyList();lyricJob?.cancel()
   lyricJob=scope.launch{
    val result=runCatching{LyricsRepository.load(applicationContext,title,artist,duration)}.getOrNull()
    if(selectedId==id && activeTrackKey==trackKey)lyricLines=result?.lines.orEmpty()
   }
   scope.launch{publishTheme(track)}
  }
  val pos=CompanionPlaybackState.estimatedPositionMs(track)
  WallpaperPlaybackState.publishLyric(lyricLines.lastOrNull{it.timeMs<=pos}?.text)
 }
 private fun cacheArtwork(bitmap:Bitmap,id:String):String?=runCatching{
  val file=File(cacheDir,"companion_art_${id.hashCode()}.jpg")
  FileOutputStream(file).use{bitmap.compress(Bitmap.CompressFormat.JPEG,88,it)}
  Uri.fromFile(file).toString()
 }.getOrNull()
 private suspend fun publishTheme(track:CompanionTrack)=withContext(Dispatchers.IO){
  val uri=track.artworkUri?.let(Uri::parse)?:return@withContext
  val bitmap=runCatching{if(uri.scheme=="content"||uri.scheme=="file")contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it)}else null}.getOrNull()?:return@withContext
  try{
   val p=Palette.from(bitmap).maximumColorCount(16).generate()
   WallpaperPlaybackState.publishTrack(track.artworkUri,p.dominantSwatch?.rgb?:0xFF171522.toInt(),p.vibrantSwatch?.rgb?:p.lightVibrantSwatch?.rgb?:0xFF8065B5.toInt(),p.mutedSwatch?.rgb?:p.darkMutedSwatch?.rgb?:0xFF393044.toInt(),track.title,track.artist)
  }finally{bitmap.recycle()}
 }
 override fun onListenerDisconnected(){
  sessionsListener?.let{l->manager?.let{m->runCatching{m.removeOnActiveSessionsChangedListener(l)}}}
  sessionsListener=null;pollJob?.cancel();controllers.keys.toList().forEach(::removeController)
  controllers.clear();callbacks.clear();selectedId=null;activeTrackKey=null;cachedArtworkKey=null;cachedArtworkUri=null;CompanionPlaybackState.clear()
  super.onListenerDisconnected()
 }
 override fun onDestroy(){
  sessionsListener?.let{l->manager?.let{m->runCatching{m.removeOnActiveSessionsChangedListener(l)}}}
  pollJob?.cancel();controllers.keys.toList().forEach(::removeController);scope.cancel();super.onDestroy()
 }
}
