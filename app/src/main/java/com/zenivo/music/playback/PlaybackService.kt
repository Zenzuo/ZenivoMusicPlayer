package com.zenivo.music.playback

import android.app.PendingIntent
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.zenivo.music.MainActivity
import com.zenivo.music.R
import com.zenivo.music.ZenivoApplication
import com.zenivo.music.data.SavedQueue
import com.zenivo.music.data.hasAudioPermission
import com.zenivo.music.data.restoreQueue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

@UnstableApi
class PlaybackService : MediaSessionService() {
    private lateinit var player: ExoPlayer
    private lateinit var session: MediaSession
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val saveMutex = Mutex()
    private var restored = false
    private val app get() = application as ZenivoApplication

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true,
            )
            setHandleAudioBecomingNoisy(true)
            setWakeMode(C.WAKE_MODE_LOCAL)
        }
        session = MediaSession.Builder(this, player)
            .setSessionActivity(
                PendingIntent.getActivity(
                    this, 0, Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                ): MediaSession.ConnectionResult =
                    if (controller.packageName == packageName || controller.isTrusted) {
                        super.onConnect(session, controller)
                    } else {
                        MediaSession.ConnectionResult.reject()
                    }

                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: List<MediaItem>,
                ): ListenableFuture<List<MediaItem>> {
                    val invalid = mediaItems.any {
                        val uri = Uri.parse(it.mediaId)
                        uri.scheme != "content" || uri.authority != "media" ||
                            !uri.path.orEmpty().matches("/external/audio/media/\\d+".toRegex())
                    }
                    if (invalid) {
                        return Futures.immediateFailedFuture(
                            IllegalArgumentException("Only local MediaStore audio is supported"),
                        )
                    }
                    return Futures.immediateFuture(mediaItems.map {
                        it.buildUpon().setUri(it.mediaId).build()
                    })
                }
            }).build()
        player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (restored) persistQueue()
            }
        })
        scope.launch {
            try {
                val saved = app.preferences.readQueue()
                if (saved.uris.isNotEmpty() && hasAudioPermission()) {
                    val queue = restoreQueue(saved, app.library.scan())
                    // A controller may already have selected a new queue while storage was loading.
                    if (player.mediaItemCount == 0 && queue.songs.isNotEmpty()) {
                        player.setMediaItems(queue.songs.map { it.toMediaItem() }, queue.index, queue.positionMs)
                        player.shuffleModeEnabled = saved.shuffle
                        player.repeatMode = saved.repeat
                        player.prepare()
                    }
                }
            } catch (error: IOException) {
                reportStorageError(error)
            } catch (error: SecurityException) {
                reportStorageError(error)
            } catch (error: SQLiteException) {
                reportStorageError(error)
            } finally {
                restored = true
            }
            while (true) {
                persistQueue()
                delay(5_000)
            }
        }
    }

    private fun persistQueue() {
        if (!restored || player.mediaItemCount == 0) return
        val queue = SavedQueue(
            List(player.mediaItemCount) { player.getMediaItemAt(it).mediaId },
            player.currentMediaItemIndex.coerceAtLeast(0),
            player.currentPosition.coerceAtLeast(0),
            player.shuffleModeEnabled,
            player.repeatMode,
        )
        app.applicationScope.launch {
            saveMutex.withLock {
                try {
                    app.preferences.saveQueue(queue)
                } catch (error: IOException) {
                    reportStorageError(error)
                }
            }
        }
    }

    private fun reportStorageError(error: Throwable) {
        Log.e("ZenivoPlayback", "Cannot restore or save playback", error)
        session.setSessionExtras(Bundle().apply {
            putString(STORAGE_ERROR, getString(R.string.storage_failed, error.localizedMessage))
        })
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = session

    override fun onDestroy() {
        persistQueue()
        scope.cancel()
        session.release()
        player.release()
        super.onDestroy()
    }

    companion object {
        const val STORAGE_ERROR = "zenivo.storage_error"
    }
}
