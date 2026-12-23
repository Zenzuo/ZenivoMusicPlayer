package com.zenivo.music.data

import java.text.Normalizer
import java.util.Locale

data class Song(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val folder: String,
    val durationMs: Long,
    val dateAdded: Long,
    val artworkUri: String?,
)

enum class SongSort { TITLE, ARTIST, ALBUM, RECENT }
enum class AppTheme { SYSTEM, LIGHT, DARK }
enum class LibraryTab { SONGS, ALBUMS, ARTISTS, FOLDERS }

data class SongGroup(val key: String, val name: String, val songs: List<Song>)

private fun String.searchKey(): String =
    Normalizer.normalize(trim(), Normalizer.Form.NFD)
        .replace("\\p{M}+".toRegex(), "")
        .lowercase(Locale.ROOT)

fun filterSongs(songs: List<Song>, query: String): List<Song> {
    val words = query.searchKey().split("\\s+".toRegex()).filter { it.isNotEmpty() }
    return if (words.isEmpty()) songs else songs.filter { song ->
        val text = "${song.title} ${song.artist} ${song.album}".searchKey()
        words.all { it in text }
    }
}

fun sortSongs(songs: List<Song>, sort: SongSort): List<Song> = when (sort) {
    SongSort.TITLE -> songs.sortedWith(compareBy<Song> { it.title.searchKey() }.thenBy { it.uri })
    SongSort.ARTIST -> songs.sortedWith(
        compareBy<Song> { it.artist.searchKey() }.thenBy { it.title.searchKey() }.thenBy { it.uri },
    )
    SongSort.ALBUM -> songs.sortedWith(
        compareBy<Song> { it.album.searchKey() }.thenBy { it.title.searchKey() }.thenBy { it.uri },
    )
    SongSort.RECENT -> songs.sortedWith(compareByDescending<Song> { it.dateAdded }.thenBy { it.uri })
}

fun groupSongs(songs: List<Song>, tab: LibraryTab): List<SongGroup> {
    require(tab != LibraryTab.SONGS)
    return songs.groupBy {
        when (tab) {
            LibraryTab.ALBUMS -> it.albumId.toString()
            LibraryTab.ARTISTS -> it.artist
            LibraryTab.FOLDERS -> it.folder
            LibraryTab.SONGS -> error("Songs are not grouped")
        }
    }.map { (key, items) ->
        SongGroup(
            key,
            when (tab) {
                LibraryTab.ALBUMS -> items.first().album
                LibraryTab.ARTISTS -> items.first().artist
                LibraryTab.FOLDERS -> items.first().folder
                LibraryTab.SONGS -> error("Songs are not grouped")
            },
            items,
        )
    }.sortedWith(compareBy<SongGroup> { it.name.searchKey() }.thenBy { it.key })
}
