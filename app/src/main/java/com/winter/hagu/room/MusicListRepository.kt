package com.winter.hagu.room

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.winter.hagu.R
import kotlinx.coroutines.flow.Flow

class MusicListRepository(
    private val database: AppDataBase,
    private val songDao: SongDao,
    private val playlistDao: PlaylistDao,
    private val playlistSongDao: PlaylistSongDao
) {
    fun getAllSongs(): Flow<List<Song>> = songDao.getAll()
    fun getAllPlaylists(): Flow<List<Playlist>> = playlistDao.getAll()

    suspend fun insertSongs(songs: List<Song>) = songDao.insertAll(songs)

    suspend fun createPlaylist(name: String, coverUri: Uri?): Long =
        playlistDao.insert(Playlist(name = name, coverUri = coverUri))

    fun getSongsInPlaylist(playlistId: Long): Flow<List<Song>> =
        playlistSongDao.getSongsInPlaylist(playlistId)

    suspend fun deleteById(id: Long?) {
        if (id != null) {
            songDao.deleteById(id)
        }
    }
    suspend fun addSongsToPlaylist(playlistId: Long, songs: List<Song>) {
        database.withTransaction {
            playlistDao.insertSongs(songs)
            val pos = playlistSongDao.nextPos(playlistId)
            val refs = songs.mapIndexed { index, song ->
                PlaylistSongCrossRef(playlistId, song.songId, pos + index)
            }
            playlistSongDao.insertCrossRefs(refs)
        }
    }

    suspend fun addSongToPlaylist(playlistId: Long, song: Song) {
        database.withTransaction {
            val pos = playlistSongDao.nextPos(playlistId)
            val ref = PlaylistSongCrossRef(playlistId, song.songId, pos)
            playlistSongDao.insertCrossRef(ref)
        }
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) =
        playlistSongDao.removeFromPlaylist(playlistId, songId)

    suspend fun removePlaylist(playlistId: Long) =
        playlistDao.deleteById(playlistId)

    fun searchSongs(keyword: String, mode: Int): Flow<List<Song>> {
        val k = keyword.trim()
        if (k.isEmpty()) return songDao.getAll()
        return when (mode) {
            1 -> songDao.searchArtist(k)
            2 -> songDao.searchAlbum(k)
            else -> songDao.searchTitle(k) //include 0
        }
    }

    suspend fun syncSongs(context: Context, songs: List<Song>): String {
        val stale = mutableListOf<Long>()
        database.withTransaction {
            songDao.insertAll(songs)
            val keep = songs.mapTo(HashSet()) { it.songId }
            stale.addAll(songDao.getAllIds().filterNot { it in keep })
            stale.chunked(100).forEach { songDao.deleteByIds(it) }
        }
        return context.getString(R.string.scan_count, stale.size)
    }
}