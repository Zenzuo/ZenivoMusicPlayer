package com.zenivo.music

import android.app.Application
import androidx.room.Room
import com.zenivo.music.data.MusicDatabase
import com.zenivo.music.data.MusicLibrary
import com.zenivo.music.data.MusicPreferences
import com.zenivo.music.data.musicPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class ZenivoApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val database by lazy {
        Room.databaseBuilder(this, MusicDatabase::class.java, "zenivo.db").build()
    }
    val library by lazy { MusicLibrary(this) }
    val preferences by lazy { MusicPreferences(musicPreferences) }
}
