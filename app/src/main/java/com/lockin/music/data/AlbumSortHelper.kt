package com.lockin.music.data

object AlbumSortHelper {
    fun <T> sortAlbumTracks(
        tracks: List<T>,
        trackNumberSelector: (T) -> Int,
        titleSelector: (T) -> String
    ): List<T> = tracks.sortedWith(
        compareBy<T>(
            { num ->
                val n = trackNumberSelector(num)
                if (n > 0) n else Int.MAX_VALUE
            },
            { titleSelector(it).lowercase() }
        )
    )
}
