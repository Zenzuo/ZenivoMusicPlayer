package com.zenivo.music.ui

import android.content.ComponentName
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.media3.common.util.UnstableApi
import com.zenivo.music.MainActivity
import com.zenivo.music.ZenivoApplication
import com.zenivo.music.playback.PlaybackService
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.cancel
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config

@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AppFlowTest {
    private lateinit var service: ServiceController<PlaybackService>
    @get:Rule(order = 0) val serviceBinding = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<ZenivoApplication>()
            service = Robolectric.buildService(PlaybackService::class.java).create()
            shadowOf(app).setComponentNameAndServiceForBindService(
                ComponentName(app, PlaybackService::class.java),
                service.get().onBind(Intent("androidx.media3.session.MediaSessionService")),
            )
        }

        override fun after() {
            service.destroy()
            val app = ApplicationProvider.getApplicationContext<ZenivoApplication>()
            app.applicationScope.cancel()
            app.database.close()
        }
    }
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun navigateWithoutAudioPermissionAndManageLocalPlaylists() {
        compose.onNodeWithText("Escanear biblioteca").assertIsDisplayed()
        compose.onAllNodesWithText("Buscar").onLast().performClick()
        compose.onNodeWithText("Título, artista o álbum").performTextInput("Local")
        compose.onNodeWithText("Escanear biblioteca").assertIsDisplayed()
        compose.onAllNodesWithText("Ajustes").onLast().performClick()
        compose.onNodeWithText("Tema").assertIsDisplayed()
        compose.onAllNodesWithText("Listas").onLast().performClick()
        compose.onNodeWithContentDescription("Crear lista").performClick()
        compose.onNodeWithText("Nombre de la lista").performTextInput("Viaje")
        compose.onNodeWithText("Guardar").performClick()
        compose.waitUntil(10_000) {
            compose.waitForIdle()
            compose.onAllNodesWithText("Viaje").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Viaje").performClick()
        compose.onNodeWithContentDescription("Cambiar nombre").performClick()
        compose.onNodeWithText("Nombre de la lista").performTextReplacement("Ruta")
        compose.onNodeWithText("Guardar").performClick()
        compose.waitUntil(10_000) {
            compose.waitForIdle()
            compose.onAllNodesWithText("Ruta").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Eliminar lista").performClick()
        compose.onNodeWithText("Eliminar").performClick()
        compose.waitUntil(10_000) {
            compose.waitForIdle()
            compose.onAllNodesWithText("Ruta").fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithText("Favoritos").assertIsDisplayed()
    }
}
