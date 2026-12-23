package com.zenivo.music.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.zenivo.music.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

fun audioPermission(): String = if (Build.VERSION.SDK_INT >= 33) {
    Manifest.permission.READ_MEDIA_AUDIO
} else {
    Manifest.permission.READ_EXTERNAL_STORAGE
}

fun Context.hasAudioPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, audioPermission()) == PackageManager.PERMISSION_GRANTED

class MusicLibrary(private val context: Context) {
    @Suppress("DEPRECATION")
    suspend fun scan(): List<Song> = withContext(Dispatchers.IO) {
        if (!context.hasAudioPermission()) throw SecurityException(context.getString(R.string.permission_denied))
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val folderColumn = if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.Audio.Media.RELATIVE_PATH
        } else {
            MediaStore.Audio.Media.DATA
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            folderColumn,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
        )
        val cursor = context.contentResolver.query(
            collection, projection, "${MediaStore.Audio.Media.DURATION} > 0", null, null,
        ) ?: throw IOException("MediaStore returned no cursor")
        cursor.use {
            val id = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val title = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artist = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val album = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumId = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val folder = it.getColumnIndexOrThrow(folderColumn)
            val duration = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val added = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            buildList {
                while (it.moveToNext()) {
                    val albumKey = it.getLong(albumId)
                    val rawFolder = it.getString(folder).orEmpty()
                    add(
                        Song(
                            uri = ContentUris.withAppendedId(collection, it.getLong(id)).toString(),
                            title = it.getString(title).metadataOr(context.getString(R.string.unknown_title)),
                            artist = it.getString(artist).metadataOr(context.getString(R.string.unknown_artist)),
                            album = it.getString(album).metadataOr(context.getString(R.string.unknown_album)),
                            albumId = albumKey,
                            folder = (if (Build.VERSION.SDK_INT >= 29) rawFolder.trimEnd('/')
                            else rawFolder.substringBeforeLast('/', "")).ifBlank {
                                context.getString(R.string.root_folder)
                            },
                            durationMs = it.getLong(duration),
                            dateAdded = it.getLong(added),
                            artworkUri = if (albumKey > 0) {
                                "content://media/external/audio/albumart/$albumKey"
                            } else null,
                        ),
                    )
                }
            }
        }
    }
}

private fun String?.metadataOr(fallback: String): String =
    if (isNullOrBlank() || this == MediaStore.UNKNOWN_STRING) fallback else this
