package com.musicnova.app
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
object InternetArchiveRepository {
 private const val SEARCH="https://archive.org/advancedsearch.php"
 private const val METADATA="https://archive.org/metadata/"
 suspend fun search(query:String,page:Int=1):CatalogPage=withContext(Dispatchers.IO){
  val terms=if(query.isBlank()) "mediatype:audio" else "mediatype:audio AND (${query.trim()})"
  val uri=Uri.parse(SEARCH).buildUpon().appendQueryParameter("q",terms).appendQueryParameter("fl[]","identifier").appendQueryParameter("fl[]","title").appendQueryParameter("fl[]","creator").appendQueryParameter("rows","10").appendQueryParameter("page",page.toString()).appendQueryParameter("output","json").build().toString()
  val json=request(uri);val docs=json.optJSONObject("response")?.optJSONArray("docs")
  val tracks=buildList {
   for(i in 0 until (docs?.length()?:0)){
    val item=docs?.optJSONObject(i)?:continue;val id=item.optString("identifier");if(id.isBlank()||id=="null")continue
    val stream=runCatching{playableFile(id)}.getOrNull()?:continue
    add(OnlineTrack(id="archive:$id",title=item.optString("title",id),artist=item.optString("creator","Internet Archive").let{if(it.startsWith("["))"Internet Archive" else it},durationSeconds=stream.second,artworkUrl="https://archive.org/services/img/$id",streamUrl=stream.first,source="Internet Archive"))
   }
  }
  CatalogPage(tracks,page+1,(docs?.length()?:0)==10)
 }
 suspend fun resolve(identifier:String):String=withContext(Dispatchers.IO){playableFile(identifier).first}
 suspend fun getTrack(identifier:String):OnlineTrack=withContext(Dispatchers.IO){
  val json=request("$METADATA${Uri.encode(identifier)}");val meta=json.optJSONObject("metadata")?:JSONObject()
  val stream=playableFile(identifier)
  OnlineTrack(id="archive:$identifier",title=meta.optString("title",identifier),artist=meta.optString("creator","Internet Archive"),durationSeconds=stream.second,artworkUrl="https://archive.org/services/img/$identifier",streamUrl=stream.first,source="Internet Archive")
 }
 private fun playableFile(identifier:String):Pair<String,Int>{
  val json=request("$METADATA${Uri.encode(identifier)}");val files=json.optJSONArray("files")?:throw IllegalStateException("No files")
  val candidates=(0 until files.length()).mapNotNull{files.optJSONObject(it)}.filter{f->
   val n=f.optString("name").lowercase();val format=f.optString("format").lowercase()
   !f.optBoolean("private",false)&&(n.endsWith(".mp3")||n.endsWith(".ogg")||n.endsWith(".flac")||n.endsWith(".m4a")||format.contains("mp3")||format.contains("ogg")||format.contains("flac")||format.contains("mpeg4"))
  }.sortedBy{if(it.optString("name").lowercase().endsWith(".mp3"))0 else 1}
  val f=candidates.firstOrNull()?:throw IllegalStateException("No publicly streamable audio file")
  return "https://archive.org/download/${Uri.encode(identifier)}/${Uri.encode(f.optString("name"))}" to (f.optString("length").toDoubleOrNull()?.toInt()?:0)
 }
 private fun request(url:String):JSONObject{
  val c=(URL(url).openConnection() as HttpURLConnection).apply{connectTimeout=12000;readTimeout=20000;setRequestProperty("Accept","application/json");setRequestProperty("User-Agent","MusicNova-Android/1.0")}
  try{val code=c.responseCode;if(code !in 200..299)throw IllegalStateException("Internet Archive returned HTTP $code");return JSONObject(c.inputStream.bufferedReader().use{it.readText()})}finally{c.disconnect()}
 }
}
