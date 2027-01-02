package com.winter.hagu.room

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Dao
interface SongDao {
    @Query("SELECT * FROM songs")
    fun getAll(): Flow<List<Song>>

    @Query("SELECT songId FROM songs")
    suspend fun getAllIds(): List<Long>

    @Query("SELECT * FROM songs WHERE songId = :id")
    suspend fun getById(id: Long): Song?

    @Upsert
    suspend fun insertAll(songs: List<Song>)

    @Upsert
    suspend fun insert(song: Song)

    @Delete
    suspend fun delete(songs: Song)
    @Query("DELETE FROM songs WHERE songId = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM songs WHERE songId IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("""
        SELECT * FROM songs
        WHERE title LIKE '%' || :keyword || '%'
    """)
    fun searchTitle(keyword: String): Flow<List<Song>>

    @Query("""
        SELECT * FROM songs
        WHERE artist LIKE '%' || :keyword || '%'
    """
    )
    fun searchArtist(keyword: String): Flow<List<Song>>

    @Query("""
       SELECT * FROM songs
        WHERE album LIKE '%' || :keyword || '%'
    """
    )
    fun searchAlbum(keyword: String): Flow<List<Song>>
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists")
    fun getAll(): Flow<List<Playlist>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(playlist: Playlist): Long


    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSongs(songs: List<Song>)

    @Delete
    suspend fun delete(playlist: Playlist)

    @Query("DELETE FROM playlists WHERE playlistId = :playlistId")
    suspend fun deleteById(playlistId: Long)
}

@Dao
interface PlaylistSongDao {
    @Query("""
        SELECT songs.* FROM songs
        INNER JOIN playlist_song_cross_ref AS ref
            ON songs.songId = ref.songId
        WHERE ref.playlistId = :playlistId
        ORDER BY ref.pos ASC
    """)
    fun getSongsInPlaylist(playlistId: Long): Flow<List<Song>>

    @Query("SELECT COALESCE(MAX(pos), -1) + 1 FROM playlist_song_cross_ref WHERE playlistId = :playlistId")
    suspend fun nextPos(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRef(ref: PlaylistSongCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefs(refs: List<PlaylistSongCrossRef>)

    @Query("DELETE FROM playlist_song_cross_ref WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeFromPlaylist(playlistId: Long, songId: Long)
}