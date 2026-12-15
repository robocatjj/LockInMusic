package com.lockin.music.data

import android.net.Uri

data class AudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri,
    val folderName: String,
    val folderPath: String,
    val mimeType: String,
    val bitrate: Int,
    val sampleRate: Int,
    val sizeBytes: Long,
    val albumId: Long = 0L,
    val trackNumber: Int = 0
) {
    val displayTrackNumber: Int
        get() = if (trackNumber > 0) trackNumber % 1000 else 0

    val audioFormatBadge: String
        get() = AudioFormatFormatter.formatBadge(mimeType, bitrate, sampleRate)
}
