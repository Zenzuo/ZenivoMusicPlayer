package com.zenivo.music

import android.app.Application
import android.content.ComponentName
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.zenivo.music.data.AppTheme
import com.zenivo.music.data.Favorite
import com.zenivo.music.data.Playlist
import com.zenivo.music.data.PlaylistSong
import com.zenivo.music.data.Settings
import com.zenivo.music.data.Song
import com.zenivo.music.data.SongSort
import com.zenivo.music.data.hasAudioPermission
import com.zenivo.music.playback.PlaybackService
import com.zenivo.music.playback.toMediaItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.concurrent.ExecutionException

data class LibraryState(
    val songs: List<Song> = emptyList(),
    val hasPermission: Boolean = false,
    val scanning: Boolean = false,
    val favorites: Set<String> = emptySet(),
    val playlists: List<Playlist> = emptyList(),
    val playlistSongs: List<PlaylistSong> = emptyList(),
    val settings: Settings = Settings(),
)

data class PlaybackState(
    val connected: Boolean = false,
    val songUri: String? = null,
    val title: String = "",
    val artist: String = "",
    val artworkUri: String? = null,
    val playing: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val shuffle: Boolean = false,
    val repeat: Int = Player.REPEAT_MODE_OFF,
    val queue: List<String> = emptyList(),
    val queueIndex: Int = 0,
    val canPrevious: Boolean = false,
    val canNext: Boolean = false,
)

@UnstableApi
class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ZenivoApplication
    private val dao = app.database.musicDao()
    private val mutableLibrary = MutableStateFlow(LibraryState(hasPermission = app.hasAudioPermission()))
    val library: StateFlow<LibraryState> = mutableLibrary.asStateFlow()
    private val mutablePlayback = MutableStateFlow(PlaybackState())
    val playback: StateFlow<PlaybackState> = mutablePlayback.asStateFlow()
    private val mutableError = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = mutableError.asStateFlow()
    private var scanJob: Job? = null
    private var controller: MediaController? = null
    private var lastPlayerError: String? = null
    private var lastStorageError: String? = null
    private val controllerFuture = MediaController.Builder(
        app, SessionToken(app, ComponentName(app, PlaybackService::class.java)),
    ).setListener(object : MediaController.Listener {
        override fun onDisconnected(controller: MediaController) {
            this@MusicViewModel.controller = null
            mutablePlayback.update { it.copy(connected = false) }
            showError(R.string.connection_failed, "Servicio desconectado")
        }
    }).buildAsync()

    init {
        observe(dao.favorites()) { items -> mutableLibrary.update { it.copy(favorites = items.map { f -> f.songUri }.toSet()) } }
        observe(dao.playlists()) { items -> mutableLibrary.update { it.copy(playlists = items) } }
        observe(dao.playlistSongs()) { items -> mutableLibrary.update { it.copy(playlistSongs = items) } }
        observe(app.preferences.settings) { settings -> mutableLibrary.update { it.copy(settings = settings) } }
        controllerFuture.addListener({
            if (controllerFuture.isCancelled) return@addListener
            try {
                controller = controllerFuture.get()
            } catch (error: ExecutionException) {
                showError(R.string.connection_failed, error.cause?.localizedMessage)
            } catch (error: InterruptedException) {
                Thread.currentThread().interrupt()
                showError(R.string.connection_failed, error.localizedMessage)
            }
        }, ContextCompat.getMainExecutor(app))
        viewModelScope.launch {
            while (true) {
                controller?.let { updatePlayback(it) }
                delay(500)
            }
        }
    }

    private fun <T> observe(flow: Flow<T>, onValue: (T) -> Unit) {
        viewModelScope.launch {
            flow.catch { error ->
                when (error) {
                    is IOException, is SQLiteException -> showError(R.string.storage_failed, error.localizedMessage)
                    else -> throw error
                }
            }.collect(onValue)
        }
    }

    fun refreshPermission() {
        val granted = app.hasAudioPermission()
        val previouslyGranted = library.value.hasPermission
        mutableLibrary.update { it.copy(hasPermission = granted, songs = if (granted) it.songs else emptyList()) }
        if (granted && (!previouslyGranted || library.value.songs.isEmpty())) scan()
        if (!granted) controller?.pause()
    }

    fun scan() {
        if (scanJob?.isActive == true) return
        scanJob = viewModelScope.launch {
            mutableLibrary.update { it.copy(scanning = true) }
            try {
                val songs = app.library.scan()
                mutableLibrary.update { it.copy(songs = songs, hasPermission = true) }
            } catch (error: SecurityException) {
                mutableLibrary.update { it.copy(hasPermission = false, songs = emptyList()) }
                showError(R.string.scan_failed, error.localizedMessage)
            } catch (error: IOException) {
                showError(R.string.scan_failed, error.localizedMessage)
            } catch (error: SQLiteException) {
                showError(R.string.scan_failed, error.localizedMessage)
            } finally {
                mutableLibrary.update { it.copy(scanning = false) }
            }
        }
    }

    private fun updatePlayback(player: MediaController) {
        val metadata = player.mediaMetadata
        mutablePlayback.value = PlaybackState(
            connected = true,
            songUri = player.currentMediaItem?.mediaId,
            title = metadata.title?.toString().orEmpty(),
            artist = metadata.artist?.toString().orEmpty(),
            artworkUri = metadata.artworkUri?.toString(),
            playing = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0),
            durationMs = player.duration.takeUnless { it == C.TIME_UNSET }?.coerceAtLeast(0) ?: 0,
            shuffle = player.shuffleModeEnabled,
            repeat = player.repeatMode,
            queue = List(player.mediaItemCount) { player.getMediaItemAt(it).mediaId },
            queueIndex = player.currentMediaItemIndex.coerceAtLeast(0),
            canPrevious = player.hasPreviousMediaItem() || player.currentPosition > 0,
            canNext = player.hasNextMediaItem(),
        )
        val playerError = player.playerError?.let { "${it.errorCodeName}: ${it.localizedMessage}" }
        if (playerError != null && playerError != lastPlayerError) showError(R.string.player_failed, playerError)
        lastPlayerError = playerError
        val storageError = player.sessionExtras.getString(PlaybackService.STORAGE_ERROR)
        if (storageError != null && storageError != lastStorageError) mutableError.value = storageError
        lastStorageError = storageError
    }

    fun play(songs: List<Song>, song: Song) {
        val index = songs.indexOfFirst { it.uri == song.uri }
        if (index < 0 || !app.hasAudioPermission()) {
            showError(R.string.song_unavailable)
            return
        }
        withController {
            it.setMediaItems(songs.map(Song::toMediaItem), index, 0)
            it.prepare()
            it.play()
        }
    }

    fun togglePlay() = withController {
        if (it.playWhenReady) it.pause() else {
            if (it.playbackState == Player.STATE_IDLE || it.playerError != null) it.prepare()
            if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition()
            it.play()
        }
    }

    fun previous() = withController { it.seekToPrevious() }
    fun next() = withController { it.seekToNextMediaItem() }
    fun seek(positionMs: Long) = withController { it.seekTo(positionMs.coerceAtLeast(0)) }
    fun queueJump(index: Int) = withController {
        if (index in 0 until it.mediaItemCount) {
            it.seekToDefaultPosition(index)
            it.play()
        }
    }
    fun shuffle() = withController { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    fun repeat() = withController { it.repeatMode = (it.repeatMode + 1) % 3 }

    private fun withController(action: (MediaController) -> Unit) {
        val player = controller
        if (player == null) showError(R.string.connection_failed, "Reproductor no disponible")
        else action(player)
    }

    fun favorite(song: Song) = write {
        if (song.uri in library.value.favorites) dao.removeFavorite(song.uri)
        else dao.addFavorite(Favorite(song.uri))
    }
    fun createPlaylist(name: String) = write { dao.createPlaylist(name) }
    fun renamePlaylist(id: Long, name: String) = write { dao.renamePlaylist(id, name) }
    fun deletePlaylist(id: Long) = write { dao.deletePlaylist(id) }
    fun addToPlaylist(id: Long, song: Song) = write { dao.addSong(id, song.uri) }
    fun removeFromPlaylist(id: Long, uri: String) = write { dao.removeSong(id, uri) }
    fun setTheme(theme: AppTheme) = write { app.preferences.setTheme(theme) }
    fun setSort(sort: SongSort) = write { app.preferences.setSort(sort) }

    private fun write(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (error: IOException) {
                showError(R.string.storage_failed, error.localizedMessage)
            } catch (error: SQLiteException) {
                showError(R.string.storage_failed, error.localizedMessage)
            } catch (error: IllegalArgumentException) {
                showError(R.string.playlist_name_invalid)
            }
        }
    }

    fun dismissError() { mutableError.value = null }
    fun permissionDenied() { showError(R.string.permission_denied) }

    private fun showError(resource: Int, detail: String? = null) {
        val message = if (detail == null) app.getString(resource) else app.getString(resource, detail)
        Log.e("Zenivo", message)
        mutableError.value = message
    }

    override fun onCleared() {
        MediaController.releaseFuture(controllerFuture)
        super.onCleared()
    }
}
