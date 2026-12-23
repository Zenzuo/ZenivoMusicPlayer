package com.zenivo.music.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

val Context.musicPreferences by preferencesDataStore(name = "zenivo")

data class Settings(val theme: AppTheme = AppTheme.SYSTEM, val sort: SongSort = SongSort.TITLE)

data class SavedQueue(
    val uris: List<String> = emptyList(),
    val index: Int = 0,
    val positionMs: Long = 0,
    val shuffle: Boolean = false,
    val repeat: Int = 0,
)

data class RestoredQueue(val songs: List<Song>, val index: Int, val positionMs: Long)

fun restoreQueue(saved: SavedQueue, available: List<Song>): RestoredQueue {
    val byUri = available.associateBy { it.uri }
    val indexedSongs = saved.uris.mapIndexedNotNull { index, uri ->
        byUri[uri]?.let { index to it }
    }
    if (indexedSongs.isEmpty()) return RestoredQueue(emptyList(), 0, 0)
    val current = indexedSongs.indexOfFirst { it.first >= saved.index }.let {
        if (it < 0) indexedSongs.lastIndex else it
    }
    val song = indexedSongs[current]
    return RestoredQueue(
        indexedSongs.map { it.second },
        current,
        if (song.first == saved.index) saved.positionMs.coerceIn(0, song.second.durationMs) else 0,
    )
}

class MusicPreferences(private val store: DataStore<Preferences>) {
    private val themeKey = stringPreferencesKey("theme")
    private val sortKey = stringPreferencesKey("sort")
    private val queueKey = stringPreferencesKey("queue")

    val settings: Flow<Settings> = store.data.map {
        try {
            Settings(
                it[themeKey]?.let(AppTheme::valueOf) ?: AppTheme.SYSTEM,
                it[sortKey]?.let(SongSort::valueOf) ?: SongSort.TITLE,
            )
        } catch (error: IllegalArgumentException) {
            throw IOException("Invalid saved settings", error)
        }
    }

    suspend fun setTheme(theme: AppTheme) { store.edit { it[themeKey] = theme.name } }
    suspend fun setSort(sort: SongSort) { store.edit { it[sortKey] = sort.name } }

    suspend fun readQueue(): SavedQueue {
        val raw = store.data.first()[queueKey] ?: return SavedQueue()
        try {
            val json = JSONObject(raw)
            val uris = json.getJSONArray("uris")
            val queue = SavedQueue(
                List(uris.length()) { uris.getString(it) },
                json.getInt("index"),
                json.getLong("position"),
                json.getBoolean("shuffle"),
                json.getInt("repeat"),
            )
            if (queue.index < 0 || queue.positionMs < 0 || queue.repeat !in 0..2 ||
                (queue.uris.isNotEmpty() && queue.index !in queue.uris.indices)
            ) throw IOException("Invalid saved queue")
            return queue
        } catch (error: JSONException) {
            throw IOException("Invalid saved queue", error)
        }
    }

    suspend fun saveQueue(queue: SavedQueue) {
        val json = JSONObject()
            .put("uris", JSONArray(queue.uris))
            .put("index", queue.index)
            .put("position", queue.positionMs)
            .put("shuffle", queue.shuffle)
            .put("repeat", queue.repeat)
        store.edit { it[queueKey] = json.toString() }
    }
}
