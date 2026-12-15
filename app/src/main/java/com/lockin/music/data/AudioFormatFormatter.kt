package com.lockin.music.data

import java.util.Locale

object AudioFormatFormatter {

    fun formatBadge(mimeType: String, bitrate: Int, sampleRate: Int): String {
        val ext = when {
            mimeType.contains("opus", ignoreCase = true) -> "OPUS"
            mimeType.contains("webm", ignoreCase = true) -> "WEBM / OPUS"
            mimeType.contains("flac", ignoreCase = true) -> "FLAC"
            mimeType.contains("mpeg", ignoreCase = true) || mimeType.contains("mp3", ignoreCase = true) -> "MP3"
            mimeType.contains("wav", ignoreCase = true) -> "WAV"
            mimeType.contains("ogg", ignoreCase = true) || mimeType.contains("vorbis", ignoreCase = true) -> "OGG"
            mimeType.contains("mp4", ignoreCase = true) || mimeType.contains("aac", ignoreCase = true) -> "AAC"
            mimeType.contains("alac", ignoreCase = true) -> "ALAC"
            else -> mimeType.substringAfter("/", "AUDIO").uppercase(Locale.US)
        }
        val kbps = if (bitrate > 0) bitrate / 1000 else 0
        val khz = if (sampleRate > 0) String.format(Locale.US, "%.1f kHz", sampleRate / 1000f) else ""
        return buildList {
            add(ext)
            if (kbps > 0) add("$kbps kbps")
            if (khz.isNotEmpty()) add(khz)
        }.joinToString(" • ")
    }

    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}
