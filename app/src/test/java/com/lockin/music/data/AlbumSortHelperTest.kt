package com.lockin.music.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumSortHelperTest {

    private data class DummyTrack(val trackNum: Int, val title: String)

    @Test
    fun sortAlbumTracks_ordersByDiscAndTrackNumberThenTitle() {
        val input = listOf(
            DummyTrack(0, "Bonus Track"),
            DummyTrack(2001, "Disc 2 Opener"),
            DummyTrack(1002, "Second Track"),
            DummyTrack(1001, "First Track"),
            DummyTrack(0, "Another Unnumbered")
        )
        val sorted = AlbumSortHelper.sortAlbumTracks(
            tracks = input,
            trackNumberSelector = { it.trackNum },
            titleSelector = { it.title }
        )
        assertEquals(
            listOf("First Track", "Second Track", "Disc 2 Opener", "Another Unnumbered", "Bonus Track"),
            sorted.map { it.title }
        )
    }
}
