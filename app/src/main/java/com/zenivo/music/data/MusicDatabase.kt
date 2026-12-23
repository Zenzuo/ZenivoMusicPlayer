package com.zenivo.music.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class Favorite(@PrimaryKey val songUri: String)

@Entity(tableName = "playlists")
data class Playlist(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songUri"],
    foreignKeys = [
        ForeignKey(
            entity = Playlist::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("playlistId")],
)
data class PlaylistSong(val playlistId: Long, val songUri: String, val position: Int)

@Dao
abstract class MusicDao {
    @Query("SELECT * FROM favorites")
    abstract fun favorites(): Flow<List<Favorite>>

    @Query("SELECT * FROM playlists ORDER BY name COLLATE NOCASE, id")
    abstract fun playlists(): Flow<List<Playlist>>

    @Query("SELECT * FROM playlist_songs ORDER BY playlistId, position, songUri")
    abstract fun playlistSongs(): Flow<List<PlaylistSong>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addFavorite(favorite: Favorite)

    @Query("DELETE FROM favorites WHERE songUri = :uri")
    abstract suspend fun removeFavorite(uri: String)

    @Insert
    protected abstract suspend fun insertPlaylist(playlist: Playlist): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    protected abstract suspend fun updatePlaylist(id: Long, name: String)

    suspend fun createPlaylist(name: String): Long = insertPlaylist(Playlist(name = validName(name)))

    suspend fun renamePlaylist(id: Long, name: String) = updatePlaylist(id, validName(name))

    @Query("DELETE FROM playlists WHERE id = :id")
    abstract suspend fun deletePlaylist(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_songs WHERE playlistId = :id")
    protected abstract suspend fun nextPosition(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertSong(song: PlaylistSong)

    @Transaction
    open suspend fun addSong(playlistId: Long, uri: String) =
        insertSong(PlaylistSong(playlistId, uri, nextPosition(playlistId)))

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songUri = :uri")
    abstract suspend fun removeSong(playlistId: Long, uri: String)
}

fun validName(name: String): String = name.trim().also { require(it.length in 1..80) }

@Database(entities = [Favorite::class, Playlist::class, PlaylistSong::class], version = 1)
abstract class MusicDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao
}
