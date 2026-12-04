package com.musicnova.app
import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
@Entity(tableName="playlists") data class PlaylistEntity(@PrimaryKey(autoGenerate=true) val id:Long=0,val name:String)
@Entity(tableName="playlist_tracks",indices=[Index("playlistId")]) data class PlaylistTrackEntity(@PrimaryKey(autoGenerate=true) val id:Long=0,val playlistId:Long,val source:String,val sourceId:String)
@Entity(tableName="favorites") data class FavoriteEntity(@PrimaryKey val trackKey:String,val source:String,val sourceId:String,val title:String,val artist:String,val artworkUrl:String?,val durationSeconds:Int,val likedAt:Long=System.currentTimeMillis())
@Entity(tableName="recently_played",indices=[Index("playedAt")]) data class RecentlyPlayedEntity(@PrimaryKey(autoGenerate=true) val id:Long=0,val source:String,val sourceId:String,val title:String,val artist:String,val artworkUrl:String?,val durationSeconds:Int,val playedAt:Long=System.currentTimeMillis())
@Dao interface MusicLibraryDao {
 @Query("SELECT * FROM playlists ORDER BY name COLLATE NOCASE") fun playlists():Flow<List<PlaylistEntity>>
 @Query("SELECT * FROM playlist_tracks WHERE playlistId=:playlistId ORDER BY id DESC") fun playlistTracks(playlistId:Long):Flow<List<PlaylistTrackEntity>>
 @Query("SELECT * FROM favorites ORDER BY likedAt DESC") fun favorites():Flow<List<FavoriteEntity>>
 @Query("SELECT * FROM recently_played ORDER BY playedAt DESC LIMIT 100") fun recentlyPlayed():Flow<List<RecentlyPlayedEntity>>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun savePlaylist(item:PlaylistEntity):Long
 @Query("UPDATE playlists SET name=:name WHERE id=:id") suspend fun renamePlaylist(id:Long,name:String)
 @Query("DELETE FROM playlists WHERE id=:id") suspend fun deletePlaylist(id:Long)
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun addPlaylistTrack(item:PlaylistTrackEntity)
 @Query("DELETE FROM playlist_tracks WHERE playlistId=:playlistId AND source=:source AND sourceId=:sourceId") suspend fun removePlaylistTrack(playlistId:Long,source:String,sourceId:String)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun setFavorite(item:FavoriteEntity)
 @Query("DELETE FROM favorites WHERE trackKey=:key") suspend fun removeFavorite(key:String)
 @Insert suspend fun addRecent(item:RecentlyPlayedEntity)
 @Query("DELETE FROM recently_played WHERE id NOT IN (SELECT id FROM recently_played ORDER BY playedAt DESC LIMIT 100)") suspend fun trimRecent()
}
@Database(entities=[PlaylistEntity::class,PlaylistTrackEntity::class,FavoriteEntity::class,RecentlyPlayedEntity::class],version=1,exportSchema=false)
abstract class MusicLibraryDatabase:RoomDatabase(){
 abstract fun dao():MusicLibraryDao
 companion object {
  @Volatile private var instance:MusicLibraryDatabase?=null
  fun get(context:Context):MusicLibraryDatabase=instance?: synchronized(this){instance?:Room.databaseBuilder(context.applicationContext,MusicLibraryDatabase::class.java,"musicnova-library.db").build().also{instance=it}}
 }
}
