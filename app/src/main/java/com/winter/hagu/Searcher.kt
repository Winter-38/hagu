package com.winter.hagu

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.core.net.toUri
import com.winter.hagu.room.Song
import java.io.File

class Searcher {
    val songs = mutableListOf<Song>()

    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 10000"

    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.ALBUM_ID,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.SIZE,
        MediaStore.Audio.Media.DATE_ADDED,
        MediaStore.Audio.Media.DATE_MODIFIED,
        MediaStore.Audio.Media.DURATION
    )

    fun forceRescanFile(path: String = "/storage/emulated/0/Music"): List<File> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                return emptyList()
            }
        }
        val files = mutableListOf<File>()
        val root = File(path)
        if (!root.exists() || !root.isDirectory) return emptyList()
        root.listFiles()?.forEach { file ->
            if (file.isDirectory) {
                files.addAll(forceRescanFile(file.absolutePath))
            } else if (file.extension.lowercase() in listOf("mp3", "flac", "wav", "aac", "m4a")){
                files.add(file)
            }
        }
        return files
    }

    fun convertFilesToSongs(context: Context,files: List<File>): MutableList<Song> {
        val songs = mutableListOf<Song>()
        fun getCoverFromBtArr(btArr: ByteArray, name: String, context: Context): Uri? {
            return try {
                val dir = File(context.cacheDir, "covers").apply { mkdirs() }
                val file = File(dir, "${name.hashCode()}.jpg")
                file.outputStream().use { it.write(btArr) }
                Uri.fromFile(file)
            } catch (e: Exception) { null }
        }
        files.forEach {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(it.absolutePath)

                val duration = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_DURATION
                )?.toLongOrNull()
                val title = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_TITLE
                ) ?: it.nameWithoutExtension
                val album = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_ALBUM
                )
                val artist = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_ARTIST
                )
                val coverUri = retriever.embeddedPicture?.let { bytes ->
                    getCoverFromBtArr(bytes, it.nameWithoutExtension, context)
                }
                val song = Song(
                    songId = it.absolutePath.hashCode().toLong(),
                    uri = Uri.fromFile(it),
                    coverUri = coverUri,
                    title = title,
                    album = album,
                    artist = artist,
                    size = it.length(),
                    dateAdded = it.lastModified(),
                    dateModified = it.lastModified(),
                    duration = duration
                )
                songs.add(song)
            } catch (e: Exception) { null }
        }
        return songs
    }
    suspend fun queryMusicList(context: Context): List<Song> = withContext(Dispatchers.IO) {
        val cursor = context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            MediaStore.Audio.Media.TITLE
        )


        cursor?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val coverCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dateAddedCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val dateModifiedCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val durationCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val uri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,id
                )
                val coverId = c.getLong(coverCol)
                val coverUri = ContentUris.withAppendedId(
                    "content://media/external/audio/albumart".toUri(),coverId
                )
                val size = c.getLong(sizeCol)
                val dateAdded = c.getLong(dateAddedCol)
                val dateModified = c.getLong(dateModifiedCol)
                songs.add(
                    Song(
                        songId = id,
                        uri = uri,
                        coverUri = coverUri,
                        title = c.getString(titleCol),
                        album = c.getString(albumCol),
                        artist = c.getString(artistCol),
                        size = size,
                        dateAdded = dateAdded,
                        dateModified = dateModified,
                        duration = c.getLong(durationCol)
                    )
                )
            }
        }
        songs
    }
}