package com.zenivo.music.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryLogicTest {
    private fun song(
        uri: String,
        title: String = "Canción",
        artist: String = "Artista",
        album: String = "Álbum",
        albumId: Long = 1,
        folder: String = "Music",
    ) = Song(uri, title, artist, album, albumId, folder, 60_000, 0, null)

    @Test
    fun searchMatchesAccentsCaseAndMultipleMetadataFields() {
        val match = song("1", "Corazón", "Björk", "Debut")
        val other = song("2", "Otra", "Otro", "Otro")
        assertEquals(listOf(match), filterSongs(listOf(match, other), " CORAZON bjork "))
        assertEquals(listOf(match), filterSongs(listOf(match, other), "debut"))
        assertTrue(filterSongs(listOf(match), "inexistente").isEmpty())
        assertEquals(listOf(match, other), filterSongs(listOf(match, other), "  "))
    }

    @Test
    fun groupsKeepAlbumsWithSameNameAndDistinctFolderPathsSeparate() {
        val songs = listOf(
            song("1", albumId = 10, folder = "Music/Rock"),
            song("2", albumId = 20, folder = "Download/Rock"),
            song("3", albumId = 10, folder = "Music/Rock"),
        )
        assertEquals(listOf(2, 1), groupSongs(songs, LibraryTab.ALBUMS).map { it.songs.size })
        assertEquals(2, groupSongs(songs, LibraryTab.FOLDERS).size)
        assertEquals(1, groupSongs(songs, LibraryTab.ARTISTS).size)
    }

    @Test
    fun restorePreservesCurrentSongWhenEarlierFilesDisappearAndClampsPosition() {
        val saved = SavedQueue(listOf("deleted", "current", "last"), 1, 90_000)
        val restored = restoreQueue(saved, listOf(song("current"), song("last")))
        assertEquals(listOf("current", "last"), restored.songs.map { it.uri })
        assertEquals(0, restored.index)
        assertEquals(60_000L, restored.positionMs)
    }

    @Test
    fun restoreMovesToNextAvailableSongWithoutCarryingOldPosition() {
        val saved = SavedQueue(listOf("first", "deleted", "last"), 1, 20_000)
        val restored = restoreQueue(saved, listOf(song("first"), song("last")))
        assertEquals(1, restored.index)
        assertEquals(0L, restored.positionMs)
        assertTrue(restoreQueue(saved, emptyList()).songs.isEmpty())
    }

    @Test
    fun sortingIsStableAndUsesSelectedMetadata() {
        val songs = listOf(song("2", "Zulu", "Ana"), song("1", "Árbol", "Zoe"))
        assertEquals(listOf("1", "2"), sortSongs(songs, SongSort.TITLE).map { it.uri })
        assertEquals(listOf("2", "1"), sortSongs(songs, SongSort.ARTIST).map { it.uri })
    }
}
