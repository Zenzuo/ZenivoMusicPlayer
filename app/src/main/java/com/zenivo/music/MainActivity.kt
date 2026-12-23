package com.zenivo.music

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import com.zenivo.music.data.audioPermission
import com.zenivo.music.ui.ZenivoApp

@UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val model: MusicViewModel = viewModel()
            val library by model.library.collectAsStateWithLifecycle()
            val playback by model.playback.collectAsStateWithLifecycle()
            val error by model.error.collectAsStateWithLifecycle()
            val permission = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                if (granted) model.refreshPermission() else model.permissionDenied()
            }
            DisposableEffect(lifecycle, model) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) model.refreshPermission()
                }
                lifecycle.addObserver(observer)
                model.refreshPermission()
                onDispose { lifecycle.removeObserver(observer) }
            }
            ZenivoApp(
                library, playback, error, model,
                onScan = {
                    if (library.hasPermission) model.scan() else permission.launch(audioPermission())
                },
                onDeviceSettings = {
                    startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", packageName, null),
                        ),
                    )
                },
            )
        }
    }
}
