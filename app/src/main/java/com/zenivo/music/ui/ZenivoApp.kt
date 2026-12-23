package com.zenivo.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import coil.compose.AsyncImage
import com.zenivo.music.LibraryState
import com.zenivo.music.MusicViewModel
import com.zenivo.music.PlaybackState
import com.zenivo.music.R
import com.zenivo.music.data.AppTheme
import com.zenivo.music.data.LibraryTab
import com.zenivo.music.data.Playlist
import com.zenivo.music.data.PlaylistSong
import com.zenivo.music.data.Song
import com.zenivo.music.data.SongSort
import com.zenivo.music.data.filterSongs
import com.zenivo.music.data.groupSongs
import com.zenivo.music.data.sortSongs
import java.util.Locale

private enum class Destination(val label: Int, val icon: ImageVector) {
    LIBRARY(R.string.library, Icons.Default.LibraryMusic),
    SEARCH(R.string.search, Icons.Default.Search),
    PLAYLISTS(R.string.playlists, Icons.AutoMirrored.Filled.List),
    SETTINGS(R.string.settings, Icons.Default.Settings),
}

private fun LibraryTab.label(): Int = when (this) {
    LibraryTab.SONGS -> R.string.songs
    LibraryTab.ALBUMS -> R.string.albums
    LibraryTab.ARTISTS -> R.string.artists
    LibraryTab.FOLDERS -> R.string.folders
}

@OptIn(ExperimentalMaterial3Api::class)
@UnstableApi
@Composable
fun ZenivoApp(
    library: LibraryState,
    playback: PlaybackState,
    error: String?,
    model: MusicViewModel,
    onScan: () -> Unit,
    onDeviceSettings: () -> Unit,
) {
    val dark = when (library.settings.theme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }
    val colors = if (dark) DarkColors else LightColors
    MaterialTheme(colorScheme = colors) {
        var destination by rememberSaveable { mutableStateOf(Destination.LIBRARY) }
        var tab by rememberSaveable { mutableStateOf(LibraryTab.SONGS) }
        var groupKey by rememberSaveable { mutableStateOf<String?>(null) }
        var playlistId by rememberSaveable { mutableStateOf<Long?>(null) }
        var showPlayer by rememberSaveable { mutableStateOf(false) }
        var query by rememberSaveable { mutableStateOf("") }
        var nameDialog by remember { mutableStateOf(false) }
        var renaming by remember { mutableStateOf<Playlist?>(null) }
        var deleting by remember { mutableStateOf<Playlist?>(null) }
        var addingSong by remember { mutableStateOf<Song?>(null) }
        val snackbar = remember { SnackbarHostState() }
        val sorted = remember(library.songs, library.settings.sort) {
            sortSongs(library.songs, library.settings.sort)
        }
        val groups = remember(sorted, tab) {
            if (tab == LibraryTab.SONGS) emptyList() else groupSongs(sorted, tab)
        }
        val group = groups.firstOrNull { it.key == groupKey }
        val selectedPlaylist = library.playlists.firstOrNull { it.id == playlistId }
        val favoriteList = playlistId == -1L
        val title = when {
            showPlayer -> stringResource(R.string.player)
            destination == Destination.LIBRARY && group != null -> group.name
            destination == Destination.PLAYLISTS && favoriteList -> stringResource(R.string.favorites)
            destination == Destination.PLAYLISTS && selectedPlaylist != null -> selectedPlaylist.name
            else -> stringResource(destination.label)
        }
        val nested = showPlayer || (destination == Destination.LIBRARY && groupKey != null) ||
            (destination == Destination.PLAYLISTS && playlistId != null)
        val goBack: () -> Unit = {
            when {
                showPlayer -> showPlayer = false
                destination == Destination.LIBRARY -> groupKey = null
                destination == Destination.PLAYLISTS -> playlistId = null
            }
        }
        BackHandler(nested, goBack)
        LaunchedEffect(error) {
            error?.let {
                snackbar.showSnackbar(it)
                model.dismissError()
            }
        }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        if (nested) IconButton(onClick = goBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                        }
                    },
                    actions = {
                        if (destination == Destination.PLAYLISTS && !showPlayer) {
                            if (selectedPlaylist != null) {
                                IconButton(onClick = { renaming = selectedPlaylist; nameDialog = true }) {
                                    Icon(Icons.Default.Edit, stringResource(R.string.playlist_rename))
                                }
                                IconButton(onClick = { deleting = selectedPlaylist }) {
                                    Icon(Icons.Default.Delete, stringResource(R.string.playlist_delete))
                                }
                            } else if (!favoriteList) {
                                IconButton(onClick = { renaming = null; nameDialog = true }) {
                                    Icon(Icons.Default.Add, stringResource(R.string.playlist_create))
                                }
                            }
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (!showPlayer) {
                    Column {
                        if (playback.songUri != null) MiniPlayer(playback, model::togglePlay) { showPlayer = true }
                        NavigationBar {
                            Destination.entries.forEach { item ->
                                NavigationBarItem(
                                    selected = destination == item,
                                    onClick = { destination = item },
                                    icon = { Icon(item.icon, null) },
                                    label = { Text(stringResource(item.label)) },
                                )
                            }
                        }
                    }
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (showPlayer) {
                    PlayerScreen(library, playback, model)
                } else {
                    when (destination) {
                        Destination.LIBRARY -> Column {
                            if (groupKey == null) ScrollableTabRow(selectedTabIndex = tab.ordinal, edgePadding = 8.dp) {
                                LibraryTab.entries.forEach { item ->
                                    Tab(
                                        selected = tab == item,
                                        onClick = { tab = item },
                                        text = { Text(stringResource(item.label())) },
                                    )
                                }
                            }
                            when {
                                !library.hasPermission -> PermissionPrompt(onScan, onDeviceSettings)
                                library.scanning -> Loading()
                                sorted.isEmpty() -> EmptyLibrary(onScan)
                                groupKey != null -> SongList(
                                    group?.songs.orEmpty(), library.favorites, playback.songUri,
                                    onPlay = { model.play(group?.songs.orEmpty(), it) },
                                    onFavorite = model::favorite, onAdd = { addingSong = it },
                                )
                                tab == LibraryTab.SONGS -> SongList(
                                    sorted, library.favorites, playback.songUri,
                                    onPlay = { model.play(sorted, it) },
                                    onFavorite = model::favorite, onAdd = { addingSong = it },
                                )
                                else -> LazyColumn {
                                    items(groups, key = { it.key }) { item ->
                                        ListItem(
                                            modifier = Modifier.clickable { groupKey = item.key },
                                            headlineContent = { Text(item.name) },
                                            supportingContent = { Text(pluralStringResource(R.plurals.song_count, item.songs.size, item.songs.size)) },
                                            leadingContent = {
                                                Icon(
                                                    when (tab) {
                                                        LibraryTab.ALBUMS -> Icons.Default.Album
                                                        LibraryTab.ARTISTS -> Icons.Default.Person
                                                        else -> Icons.Default.Folder
                                                    },
                                                    null,
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        Destination.SEARCH -> Column {
                            OutlinedTextField(
                                value = query, onValueChange = { query = it },
                                label = { Text(stringResource(R.string.search_hint)) },
                                leadingIcon = { Icon(Icons.Default.Search, null) },
                                singleLine = true, modifier = Modifier.fillMaxWidth().padding(16.dp),
                            )
                            if (!library.hasPermission) PermissionPrompt(onScan, onDeviceSettings)
                            else {
                                val results = remember(sorted, query) { filterSongs(sorted, query) }
                                SongList(
                                    results, library.favorites, playback.songUri,
                                    onPlay = { model.play(results, it) },
                                    onFavorite = model::favorite, onAdd = { addingSong = it },
                                    emptyText = R.string.no_results,
                                )
                            }
                        }
                        Destination.PLAYLISTS -> {
                            if (playlistId == null) {
                                LazyColumn {
                                    item {
                                        ListItem(
                                            modifier = Modifier.clickable { playlistId = -1L },
                                            headlineContent = { Text(stringResource(R.string.favorites)) },
                                            supportingContent = { Text(pluralStringResource(R.plurals.song_count, library.favorites.size, library.favorites.size)) },
                                            leadingContent = { Icon(Icons.Default.Favorite, null) },
                                        )
                                    }
                                    items(library.playlists, key = { it.id }) { item ->
                                        ListItem(
                                            modifier = Modifier.clickable { playlistId = item.id },
                                            headlineContent = { Text(item.name) },
                                            supportingContent = {
                                                val count = library.playlistSongs.count { it.playlistId == item.id }
                                                Text(pluralStringResource(R.plurals.song_count, count, count))
                                            },
                                            leadingContent = { Icon(Icons.AutoMirrored.Filled.List, null) },
                                        )
                                    }
                                    item {
                                        TextButton(
                                            onClick = { renaming = null; nameDialog = true },
                                            modifier = Modifier.padding(16.dp),
                                        ) { Text(stringResource(R.string.playlist_create)) }
                                    }
                                }
                            } else {
                                val entries = library.playlistSongs.filter { it.playlistId == playlistId }
                                val byUri = library.songs.associateBy { it.uri }
                                val songs = if (favoriteList) sorted.filter { it.uri in library.favorites }
                                else entries.mapNotNull { byUri[it.songUri] }
                                val missing = (if (favoriteList) library.favorites.size else entries.size) - songs.size
                                Column {
                                    if (!library.hasPermission) {
                                        TextButton(onClick = onScan) { Text(stringResource(R.string.scan)) }
                                    }
                                    if (missing > 0) Text(
                                        pluralStringResource(R.plurals.playlist_missing, missing, missing),
                                        modifier = Modifier.padding(16.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    SongList(
                                        songs, library.favorites, playback.songUri,
                                        onPlay = { model.play(songs, it) },
                                        onFavorite = model::favorite,
                                        onAdd = { addingSong = it },
                                        onRemove = if (!favoriteList && selectedPlaylist != null) {
                                            { song -> model.removeFromPlaylist(selectedPlaylist.id, song.uri) }
                                        } else null,
                                        unavailable = if (!favoriteList) entries.filter { it.songUri !in byUri } else emptyList(),
                                        onRemoveUnavailable = { entry ->
                                            model.removeFromPlaylist(entry.playlistId, entry.songUri)
                                        },
                                    )
                                }
                            }
                        }
                        Destination.SETTINGS -> SettingsScreen(library, model, onScan)
                    }
                }
            }
        }
        if (nameDialog) PlaylistNameDialog(
            playlist = renaming,
            onDismiss = { nameDialog = false },
            onSave = { name ->
                val playlist = renaming
                if (playlist == null) model.createPlaylist(name) else model.renamePlaylist(playlist.id, name)
                nameDialog = false
            },
        )
        deleting?.let { playlist ->
            AlertDialog(
                onDismissRequest = { deleting = null },
                title = { Text(stringResource(R.string.playlist_delete)) },
                text = { Text(stringResource(R.string.playlist_delete_confirm)) },
                confirmButton = {
                    TextButton(onClick = {
                        model.deletePlaylist(playlist.id)
                        playlistId = null
                        deleting = null
                    }) { Text(stringResource(R.string.delete)) }
                },
                dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
            )
        }
        addingSong?.let { song ->
            AlertDialog(
                onDismissRequest = { addingSong = null },
                title = { Text(stringResource(R.string.playlist_add_song)) },
                text = {
                    LazyColumn {
                        items(library.playlists, key = { it.id }) { playlist ->
                            TextButton(onClick = {
                                model.addToPlaylist(playlist.id, song)
                                addingSong = null
                            }) { Text(playlist.name) }
                        }
                        item {
                            TextButton(onClick = { renaming = null; nameDialog = true }) {
                                Text(stringResource(R.string.playlist_create))
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { addingSong = null }) { Text(stringResource(R.string.close)) } },
            )
        }
    }
}

@Composable
private fun PermissionPrompt(onScan: () -> Unit, onDeviceSettings: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(Icons.Default.LibraryMusic, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.permission_explanation))
        Button(onClick = onScan) { Text(stringResource(R.string.scan)) }
        TextButton(onClick = onDeviceSettings) { Text(stringResource(R.string.device_settings)) }
    }
}

@Composable
private fun Loading() {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.loading))
    }
}

@Composable
private fun EmptyLibrary(onScan: () -> Unit) {
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.empty_library))
        Button(onClick = onScan) { Text(stringResource(R.string.scan)) }
    }
}

@Composable
private fun SongList(
    songs: List<Song>,
    favorites: Set<String>,
    currentUri: String?,
    onPlay: (Song) -> Unit,
    onFavorite: (Song) -> Unit,
    onAdd: (Song) -> Unit,
    onRemove: ((Song) -> Unit)? = null,
    emptyText: Int = R.string.playlist_empty,
    unavailable: List<PlaylistSong> = emptyList(),
    onRemoveUnavailable: (PlaylistSong) -> Unit = {},
) {
    if (songs.isEmpty() && unavailable.isEmpty()) Text(stringResource(emptyText), Modifier.padding(24.dp))
    else LazyColumn {
        items(songs, key = { it.uri }) { song ->
            var menu by remember { mutableStateOf(false) }
            ListItem(
                modifier = Modifier.clickable { onPlay(song) },
                headlineContent = {
                    Text(
                        song.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = if (song.uri == currentUri) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                },
                supportingContent = { Text("${song.artist} · ${song.album}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingContent = { Artwork(song.artworkUri, Modifier.size(48.dp)) },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onFavorite(song) }) {
                            val favorite = song.uri in favorites
                            Icon(
                                if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                stringResource(if (favorite) R.string.favorite_remove else R.string.favorite_add),
                                tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box {
                            IconButton(onClick = { menu = true }) {
                                Icon(Icons.Default.MoreVert, stringResource(R.string.more))
                            }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.playlist_add_song)) },
                                    onClick = { menu = false; onAdd(song) },
                                )
                                if (onRemove != null) DropdownMenuItem(
                                    text = { Text(stringResource(R.string.playlist_remove_song)) },
                                    onClick = { menu = false; onRemove(song) },
                                )
                            }
                        }
                    }
                },
            )
        }
        items(unavailable, key = { "missing:${it.songUri}" }) { entry ->
            ListItem(
                headlineContent = { Text(stringResource(R.string.song_unavailable)) },
                trailingContent = {
                    IconButton(onClick = { onRemoveUnavailable(entry) }) {
                        Icon(Icons.Default.Delete, stringResource(R.string.playlist_remove_song))
                    }
                },
            )
        }
    }
}

@Composable
private fun Artwork(uri: String?, modifier: Modifier) {
    AsyncImage(
        model = uri,
        contentDescription = stringResource(R.string.artwork),
        placeholder = painterResource(R.drawable.ic_music),
        error = painterResource(R.drawable.ic_music),
        fallback = painterResource(R.drawable.ic_music),
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Composable
private fun MiniPlayer(playback: PlaybackState, onToggle: () -> Unit, onOpen: () -> Unit) {
    Surface(tonalElevation = 4.dp) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Artwork(playback.artworkUri, Modifier.size(44.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(playback.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(playback.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onToggle, enabled = playback.connected) {
                Icon(
                    if (playback.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    stringResource(if (playback.playing) R.string.pause else R.string.play),
                )
            }
        }
    }
}

@UnstableApi
@Composable
private fun PlayerScreen(library: LibraryState, playback: PlaybackState, model: MusicViewModel) {
    if (playback.songUri == null) {
        Text(stringResource(R.string.nothing_playing), Modifier.padding(24.dp))
        return
    }
    val song = library.songs.firstOrNull { it.uri == playback.songUri }
    var dragging by remember(playback.songUri) { mutableStateOf<Float?>(null) }
    val progressLabel = stringResource(R.string.progress)
    val repeatLabel = stringResource(
        when (playback.repeat) {
            Player.REPEAT_MODE_ALL -> R.string.repeat_all
            Player.REPEAT_MODE_ONE -> R.string.repeat_one
            else -> R.string.repeat_off
        },
    )
    LazyColumn(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item { Artwork(playback.artworkUri, Modifier.size(240.dp)) }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(playback.title, style = MaterialTheme.typography.headlineSmall)
                Text(playback.artist)
                song?.let {
                    Text(it.album, style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { model.favorite(it) }) {
                        val favorite = it.uri in library.favorites
                        Icon(
                            if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            stringResource(if (favorite) R.string.favorite_remove else R.string.favorite_add),
                        )
                    }
                }
            }
        }
        item {
            Column {
                Slider(
                    value = dragging ?: playback.positionMs.toFloat().coerceAtMost(playback.durationMs.toFloat()),
                    onValueChange = { dragging = it },
                    onValueChangeFinished = { dragging?.let { model.seek(it.toLong()) }; dragging = null },
                    valueRange = 0f..playback.durationMs.coerceAtLeast(1).toFloat(),
                    enabled = playback.connected && playback.durationMs > 0,
                    modifier = Modifier.semantics { contentDescription = progressLabel },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(dragging?.toLong() ?: playback.positionMs))
                    Text(formatTime(playback.durationMs))
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = model::shuffle, enabled = playback.connected) {
                    Icon(
                        Icons.Default.Shuffle, stringResource(R.string.shuffle),
                        tint = if (playback.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = model::previous, enabled = playback.connected && playback.canPrevious) {
                    Icon(Icons.Default.SkipPrevious, stringResource(R.string.previous))
                }
                Button(onClick = model::togglePlay, enabled = playback.connected) {
                    Icon(
                        if (playback.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        stringResource(if (playback.playing) R.string.pause else R.string.play),
                    )
                }
                IconButton(onClick = model::next, enabled = playback.connected && playback.canNext) {
                    Icon(Icons.Default.SkipNext, stringResource(R.string.next))
                }
                IconButton(onClick = model::repeat, enabled = playback.connected) {
                    Icon(
                        if (playback.repeat == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        repeatLabel,
                        tint = if (playback.repeat != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Text(repeatLabel, style = MaterialTheme.typography.bodySmall)
            HorizontalDivider(Modifier.padding(vertical = 16.dp))
            Text(stringResource(R.string.queue), style = MaterialTheme.typography.titleMedium)
        }
        itemsIndexed(playback.queue, key = { index, uri -> "$index:$uri" }) { index, uri ->
            val queuedSong = library.songs.firstOrNull { it.uri == uri }
            ListItem(
                modifier = Modifier.clickable(enabled = playback.connected) { model.queueJump(index) },
                headlineContent = {
                    Text(
                        queuedSong?.title ?: stringResource(R.string.song_unavailable),
                        color = if (index == playback.queueIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                },
                supportingContent = { Text(queuedSong?.artist.orEmpty()) },
                leadingContent = { Icon(Icons.Default.MusicNote, null) },
            )
        }
    }
}

private fun formatTime(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0) / 1000
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
}

@UnstableApi
@Composable
private fun SettingsScreen(library: LibraryState, model: MusicViewModel, onScan: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleMedium) }
        items(AppTheme.entries) { theme ->
            FilterChip(
                selected = theme == library.settings.theme,
                onClick = { model.setTheme(theme) },
                label = {
                    Text(stringResource(when (theme) {
                        AppTheme.SYSTEM -> R.string.theme_system
                        AppTheme.LIGHT -> R.string.theme_light
                        AppTheme.DARK -> R.string.theme_dark
                    }))
                },
            )
        }
        item { Text(stringResource(R.string.sort), style = MaterialTheme.typography.titleMedium) }
        items(SongSort.entries) { sort ->
            FilterChip(
                selected = sort == library.settings.sort,
                onClick = { model.setSort(sort) },
                label = {
                    Text(stringResource(when (sort) {
                        SongSort.TITLE -> R.string.sort_title
                        SongSort.ARTIST -> R.string.sort_artist
                        SongSort.ALBUM -> R.string.sort_album
                        SongSort.RECENT -> R.string.sort_recent
                    }))
                },
            )
        }
        item {
            Button(onClick = onScan, enabled = !library.scanning) { Text(stringResource(R.string.scan)) }
        }
        item {
            Card { Text(stringResource(R.string.privacy), Modifier.padding(16.dp)) }
        }
    }
}

@Composable
private fun PlaylistNameDialog(playlist: Playlist?, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember(playlist?.id) { mutableStateOf(playlist?.name.orEmpty()) }
    val valid = name.trim().length in 1..80
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (playlist == null) R.string.playlist_create else R.string.playlist_rename)) },
        text = {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true,
                label = { Text(stringResource(R.string.playlist_name)) },
                isError = name.isNotEmpty() && !valid,
                supportingText = {
                    if (name.isNotEmpty() && !valid) Text(stringResource(R.string.playlist_name_invalid))
                },
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim()) }, enabled = valid) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
