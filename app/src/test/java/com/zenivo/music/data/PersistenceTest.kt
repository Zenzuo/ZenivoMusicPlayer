package com.zenivo.music.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PersistenceTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test
    fun playlistsAndFavoritesSurviveReopeningAndDeletionCascades() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "persistence-test.db"
        context.deleteDatabase(name)
        var db = Room.databaseBuilder(context, MusicDatabase::class.java, name).build()
        try {
            var dao = db.musicDao()
            val id = dao.createPlaylist("  Viaje  ")
            dao.addFavorite(Favorite("content://media/external/audio/media/1"))
            dao.addSong(id, "first")
            dao.addSong(id, "first")
            dao.addSong(id, "second")
            dao.renamePlaylist(id, "Ruta")
            db.close()
            db = Room.databaseBuilder(context, MusicDatabase::class.java, name).build()
            dao = db.musicDao()
            assertEquals("Ruta", dao.playlists().first().single().name)
            assertEquals(1, dao.favorites().first().size)
            assertEquals(listOf("first", "second"), dao.playlistSongs().first().map { it.songUri })
            dao.removeSong(id, "first")
            dao.addSong(id, "third")
            assertEquals(listOf("second", "third"), dao.playlistSongs().first().map { it.songUri })
            dao.deletePlaylist(id)
            assertTrue(dao.playlists().first().isEmpty())
            assertTrue(dao.playlistSongs().first().isEmpty())
            assertEquals(1, dao.favorites().first().size)
            dao.removeFavorite("content://media/external/audio/media/1")
            assertTrue(dao.favorites().first().isEmpty())
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun settingsAndQueueSurviveNewDataStoreInstance() = runBlocking {
        val file = File(temporary.root, "settings.preferences_pb")
        val job = SupervisorJob()
        val scope = CoroutineScope(job + Dispatchers.IO)
        val first = MusicPreferences(PreferenceDataStoreFactory.create(scope = scope) { file })
        val queue = SavedQueue(listOf("song1", "song2"), 1, 42_000, true, 2)
        first.setTheme(AppTheme.DARK)
        first.setSort(SongSort.RECENT)
        first.saveQueue(queue)
        scope.cancel()
        job.join()
        val nextJob = SupervisorJob()
        val nextScope = CoroutineScope(nextJob + Dispatchers.IO)
        try {
            val second = MusicPreferences(PreferenceDataStoreFactory.create(scope = nextScope) { file })
            assertEquals(Settings(AppTheme.DARK, SongSort.RECENT), second.settings.first())
            assertEquals(queue, second.readQueue())
        } finally {
            nextScope.cancel()
            nextJob.join()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankPlaylistNameIsRejected() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MusicDatabase::class.java).build()
        try {
            db.musicDao().createPlaylist("   ")
            Unit
        } finally {
            db.close()
        }
    }
}
