# Zenivo Music Player

[Español](#español) | [English](#english)

## Español

Reproductor Android de archivos de audio locales, hecho con Kotlin y Jetpack
Compose. No requiere cuenta, servidor ni conexión a internet. La aplicación no
declara el permiso `INTERNET` y no copia, sube ni elimina archivos de música.

### Primera versión

- Biblioteca de MediaStore por canciones, álbumes, artistas y carpetas.
- Búsqueda por título, artista y álbum, sin distinguir mayúsculas ni acentos.
- Reproductor Media3/ExoPlayer: pausa, anterior, siguiente, posición, aleatorio
  y repetición de canción o cola.
- Servicio de reproducción en primer plano con sesión multimedia para
  notificación, pantalla de bloqueo y controles del sistema. Pausa al
  desconectar auriculares y respeta el foco de audio.
- Favoritos y listas con creación, cambio de nombre, adición/quita de canciones
  y eliminación. El orden de adición se conserva y no se admiten duplicados.
- Room conserva listas y favoritos. DataStore conserva tema, orden de la
  biblioteca y última cola, canción, posición, aleatorio y repetición.
- Carátula de álbum y metadatos locales, con sustitutos cuando no existen.
- Temas sistema, claro y oscuro; reescaneo manual desde ajustes.
- Icono adaptable para el inicio de Android basado en `icon.png` y temas con
  la paleta cian `#41E7FA`, azul `#011948` y oscuro `#14141E`.

Android mínimo: **8.0 (API 26)**. Compilación y destino: **API 35**.
Interfaz en español.

### Compilar

Necesitas JDK 17 o 21 y Android SDK con `platforms;android-35` y
`build-tools;35.0.0`. Abre este proyecto en Android Studio o define
`ANDROID_HOME` (alternativamente, `sdk.dir` en `local.properties`, no versionado).
El wrapper incluye Gradle 8.13.

En PowerShell, desde la raíz:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

El APK queda en `app\build\outputs\apk\debug\app-debug.apk`. Las dependencias y
herramientas se descargan durante la primera compilación; **la aplicación
instalada funciona sin red**.

### Uso y permisos

1. Copia música al almacenamiento compartido del teléfono, por ejemplo `Music`.
2. Abre Zenivo y pulsa **Escanear biblioteca**. Solo entonces se solicita
   `READ_MEDIA_AUDIO` en Android 13+ o `READ_EXTERNAL_STORAGE` en Android 8–12.
3. Elige una canción; abre el minirreproductor para ver controles y cola.
4. Usa el corazón para favoritos y el menú de una canción para añadirla a una
   lista. En **Listas** puedes crear listas, renombrarlas y eliminarlas.
5. Reescanea desde **Ajustes** después de añadir, mover o eliminar archivos.

Si se deniega el permiso, se puede volver a intentar o abrir los ajustes del
teléfono desde la pantalla inicial. Los datos de listas no se eliminan al
revocar permisos. Las entradas de archivos no disponibles se indican y se
pueden quitar de las listas.

La cola se restaura **en pausa**, sin reproducir automáticamente al abrir la
app. La posición se guarda al cambiar el estado/posición y cada cinco segundos
durante la sesión; una terminación abrupta puede perder esos últimos segundos.
Al restaurar, se omiten archivos ya no disponibles y se conserva la canción
actual si aún existe. Un cierre forzado desde ajustes detiene la reproducción,
como ocurre con otros servicios Android.

Las notificaciones de sesiones multimedia están exentas del permiso
`POST_NOTIFICATIONS` en Android 13+. Se declaran los permisos de servicio en
primer plano, reproducción multimedia y bloqueo de CPU, no permisos de red.
Las copias automáticas de Android están deshabilitadas para mantener los datos
de la app en el dispositivo.

### Pruebas

Las pruebas JVM/Robolectric cubren búsqueda, agrupación, restauración de cola,
lectura de MediaStore y permisos modernos/anteriores, persistencia de Room y
DataStore, listas sin duplicados y borrado en cascada. Una prueba de interfaz
Compose inicia la actividad con el servicio Media3 y recorre navegación,
creación, cambio de nombre y eliminación de listas sin permiso de audio.

La compilación y las pruebas JVM no sustituyen la validación del audio real,
la notificación y la pantalla de bloqueo en un dispositivo Android.

Comprobación manual en un teléfono o emulador con audio local:

- Denegar y conceder permisos; encontrar música y revisar las cuatro pestañas.
- Buscar por metadatos y reproducir el resultado; probar todos los controles.
- Bloquear la pantalla y salir con Inicio: el audio debe continuar y los
  controles multimedia deben funcionar.
- Crear/renombrar/eliminar una lista, quitar canciones y guardar favoritos.
- Cerrar y abrir la app: listas, favoritos, tema y cola deben persistir.
- Eliminar un archivo fuera de la app y reescanear; gestionar la entrada ausente.
- Activar modo avión y repetir búsqueda, reproducción y edición de listas.

No incluye streaming, descargas, cuentas, sincronización, letras ni ecualizador.

## English

An Android player for locally stored audio files, built with Kotlin and Jetpack
Compose. It requires no account, server, or internet connection. The app does not
declare the `INTERNET` permission and does not copy, upload, or delete music files.

### First version

- MediaStore library organized by songs, albums, artists, and folders.
- Search by title, artist, or album, ignoring case and accents.
- Media3/ExoPlayer controls for pause, previous, next, seeking, shuffle, and
  repeating a song or the queue.
- Foreground playback service with a media session for notifications, the
  lock screen, and system controls. Playback pauses when headphones are
  disconnected and respects audio focus.
- Favorites and playlists: create, rename, delete, and add or remove songs.
  Insertion order is preserved and duplicate songs are not allowed.
- Room stores playlists and favorites. DataStore stores the theme, library sort
  order, and last queue, song, position, shuffle, and repeat settings.
- Local album artwork and metadata, with fallbacks when unavailable.
- System, light, and dark themes; manual rescanning from settings.
- Adaptive Android launcher icon based on `icon.png`, with cyan `#41E7FA`,
  blue `#011948`, and dark `#14141E` themes.

Minimum Android version: **8.0 (API 26)**. Compile and target SDK: **API 35**.
The app interface is in Spanish.

### Build

You need JDK 17 or 21 and the Android SDK with `platforms;android-35` and
`build-tools;35.0.0`. Open the project in Android Studio or set `ANDROID_HOME`
(alternatively, set `sdk.dir` in the untracked `local.properties` file). The
wrapper uses Gradle 8.13.

From the project root in PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The APK is written to `app\build\outputs\apk\debug\app-debug.apk`. Dependencies
and tools are downloaded during the first build; **the installed app works
offline**.

### Usage and permissions

1. Copy music to shared storage on the phone, for example to `Music`.
2. Open Zenivo and tap **Escanear biblioteca** (Scan library). Only then does
   the app request `READ_MEDIA_AUDIO` on Android 13+ or `READ_EXTERNAL_STORAGE`
   on Android 8–12.
3. Select a song; open the mini player to view controls and the queue.
4. Use the heart to mark favorites and a song's menu to add it to a playlist.
   Under **Listas** (Playlists), you can create, rename, and delete playlists.
5. Rescan from **Ajustes** (Settings) after adding, moving, or deleting files.

If permission is denied, you can retry or open the phone's settings from the
initial screen. Playlist data is not deleted when permission is revoked.
Unavailable file entries are identified and can be removed from playlists.

The queue is restored **paused**, without automatically starting playback when
the app opens. Position is saved when playback state or position changes and
every five seconds during the session; an abrupt termination may lose the last
few seconds. On restoration, unavailable files are skipped and the current song
is retained if it still exists. Force-stopping the app in system settings stops
playback, as with other Android services.

Media-session notifications are exempt from the `POST_NOTIFICATIONS` permission
on Android 13+. The app declares permissions for a foreground service, media
playback, and CPU wake lock, but no network permissions. Android automatic
backups are disabled to keep app data on the device.

### Tests

JVM/Robolectric tests cover search, grouping, queue restoration, MediaStore
access and permissions on modern and older Android versions, Room and DataStore
persistence, duplicate-free playlists, and cascading deletion. A Compose UI test
starts the activity with the Media3 service and exercises navigation and
playlist creation, renaming, and deletion without audio permission.

Building and JVM tests do not replace testing actual audio, notifications, and
the lock screen on an Android device.

Manual checks on a phone or emulator containing local audio:

- Deny and grant permission; find music and inspect all four tabs.
- Search by metadata, play a result, and test all controls.
- Lock the screen and leave with Home: audio should continue and media controls
  should work.
- Create, rename, and delete a playlist; remove songs and save favorites.
- Close and reopen the app: playlists, favorites, theme, and queue should persist.
- Delete a file outside the app and rescan; manage the unavailable entry.
- Enable airplane mode and repeat search, playback, and playlist editing.

Streaming, downloads, accounts, synchronization, lyrics, and an equalizer are
not included.