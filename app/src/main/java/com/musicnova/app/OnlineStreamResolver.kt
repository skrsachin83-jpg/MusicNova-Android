package com.musicnova.app
object OnlineStreamResolver {
 suspend fun refresh(mediaId:String):String {
  val source=mediaId.substringBefore(":")
  val sourceId=mediaId.substringAfter(":", "")
  require(sourceId.isNotBlank()) { "Invalid online track ID" }
  return when(source) {
   "audius" -> "https://api.audius.co/v1/tracks/$sourceId/stream?app_name=MusicNova"
   "jamendo" -> JamendoRepository.resolveStream(sourceId)
   "archive" -> InternetArchiveRepository.resolve(sourceId)
   else -> throw IllegalArgumentException("Unsupported source")
  }
 }
}
