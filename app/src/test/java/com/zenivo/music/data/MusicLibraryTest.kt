package com.zenivo.music.data

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MusicLibraryTest {
    @Test(expected = SecurityException::class)
    fun scanRequiresUserPermission() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(context.hasAudioPermission())
        MusicLibrary(context).scan()
        Unit
    }

    @Test
    fun scanReadsMediaStoreWithLocalUrisAndUnknownMetadataFallbacks() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>()).grantPermissions(audioPermission())
        val provider = AudioProvider()
        ShadowContentResolver.registerProviderInternal("media", provider)
        val songs = MusicLibrary(context).scan()
        assertEquals(1, songs.size)
        assertEquals("content://media/external/audio/media/7", songs.single().uri)
        assertEquals("Music/Rock", songs.single().folder)
        assertTrue(songs.single().artist.isNotBlank())
        assertFalse(songs.single().artist == MediaStore.UNKNOWN_STRING)
        assertEquals("content://media/external/audio/albumart/9", songs.single().artworkUri)
        assertEquals("${MediaStore.Audio.Media.DURATION} > 0", provider.lastSelection)
    }

    @Suppress("DEPRECATION")
    @Test
    @Config(sdk = [28])
    fun legacyAndroidUsesStoragePermissionAndParentFolderPath() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("android.permission.READ_EXTERNAL_STORAGE", audioPermission())
        shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>()).grantPermissions(audioPermission())
        ShadowContentResolver.registerProviderInternal("media", AudioProvider())
        assertEquals("/storage/emulated/0/Music/Rock", MusicLibrary(context).scan().single().folder)
    }

    private class AudioProvider : ContentProvider() {
        var lastSelection: String? = null
        override fun onCreate() = true

        @Suppress("DEPRECATION")
        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor {
            lastSelection = selection
            val columns = requireNotNull(projection)
            return MatrixCursor(columns).apply {
                addRow(columns.map {
                    when (it) {
                        MediaStore.Audio.Media._ID -> 7
                        MediaStore.Audio.Media.TITLE -> "Local"
                        MediaStore.Audio.Media.ARTIST -> MediaStore.UNKNOWN_STRING
                        MediaStore.Audio.Media.ALBUM -> null
                        MediaStore.Audio.Media.ALBUM_ID -> 9
                        MediaStore.Audio.Media.RELATIVE_PATH -> "Music/Rock/"
                        MediaStore.Audio.Media.DATA -> "/storage/emulated/0/Music/Rock/local.mp3"
                        MediaStore.Audio.Media.DURATION -> 123_000L
                        MediaStore.Audio.Media.DATE_ADDED -> 42L
                        else -> error("Unexpected projection: $it")
                    }
                })
            }
        }

        override fun getType(uri: Uri) = "audio/mpeg"
        override fun insert(uri: Uri, values: ContentValues?): Uri? = error("Read-only")
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = error("Read-only")
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
            error("Read-only")
    }
}
