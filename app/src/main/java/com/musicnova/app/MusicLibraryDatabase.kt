package com.musicnova.app

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    foreignKeys = [ForeignKey(
        entity = PlaylistEntity::class,
        parentColumns = ["id"],
        childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["playlistId", "source", "sourceId"], unique = true), Index(value = ["playlistId"])]
)
data class PlaylistTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val source: String,
    val sourceId: String,
    val contentUri: String? = null,
    val title: String,
    val artist: String,
    val artworkUri: String? = null,
    val durationMs: Long = 0L,
    val position: Int = 0
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val mediaKey: String,
    val source: String,
    val sourceId: String,
    val contentUri: String? = null,
    val title: String,
    val artist: String,
    val artworkUri: String? = null,
    val durationMs: Long = 0L,
    val likedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recently_played", indices = [Index(value = ["mediaKey"], unique = true), Index(value = ["playedAt"])])
data class RecentlyPlayedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaKey: String,
    val source: String,
    val sourceId: String,
    val contentUri: String? = null,
    val title: String,
    val artist: String,
    val artworkUri: String? = null,
    val durationMs: Long = 0L,
    val playedAt: Long = System.currentTimeMillis()
)

@Dao
interface MusicLibraryDao {
    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC, name COLLATE NOCASE")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert
    suspend fun createPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun renamePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position, id")
    fun observePlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addPlaylistTrack(track: PlaylistTrackEntity): Long

    @Query("DELETE FROM playlist_tracks WHERE id = :trackId AND playlistId = :playlistId")
    suspend fun removePlaylistTrack(playlistId: Long, trackId: Long)

    @Query("UPDATE playlist_tracks SET position = :position WHERE id = :trackId AND playlistId = :playlistId")
    suspend fun movePlaylistTrack(playlistId: Long, trackId: Long, position: Int)

    @Query("SELECT * FROM favorites ORDER BY likedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE mediaKey = :mediaKey")
    suspend fun removeFavorite(mediaKey: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE mediaKey = :mediaKey)")
    suspend fun isFavorite(mediaKey: String): Boolean

    @Query("SELECT * FROM recently_played ORDER BY playedAt DESC LIMIT 100")
    fun observeRecentlyPlayed(): Flow<List<RecentlyPlayedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordRecentlyPlayed(item: RecentlyPlayedEntity)

    @Query("DELETE FROM recently_played WHERE id NOT IN (SELECT id FROM recently_played ORDER BY playedAt DESC LIMIT 100)")
    suspend fun trimRecentlyPlayed()
}

@Database(
    entities = [PlaylistEntity::class, PlaylistTrackEntity::class, FavoriteEntity::class, RecentlyPlayedEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MusicLibraryDatabase : RoomDatabase() {
    abstract fun musicLibraryDao(): MusicLibraryDao

    companion object {
        @Volatile private var INSTANCE: MusicLibraryDatabase? = null

        fun get(context: Context): MusicLibraryDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MusicLibraryDatabase::class.java,
                    "musicnova_library.db"
                ).build().also { INSTANCE = it }
            }
    }
}
