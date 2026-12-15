package com.lockin.music.data

import android.net.Uri

data class AlbumGroup(
    val name: String,
    val artist: String,
    val albumArtUri: Uri,
    val tracks: List<AudioTrack>
)

fun buildAlbums(tracks: List<AudioTrack>): List<AlbumGroup> {
    return tracks
        .groupBy { it.album.lowercase() }
        .values
        .map { group ->
            val sorted = AlbumSortHelper.sortAlbumTracks(
                tracks = group,
                trackNumberSelector = { it.trackNumber },
                titleSelector = { it.title }
            )
            val first = sorted.first()
            AlbumGroup(
                name = first.album,
                artist = first.artist,
                albumArtUri = first.albumArtUri,
                tracks = sorted
            )
        }
        .sortedBy { it.name.lowercase() }
}
