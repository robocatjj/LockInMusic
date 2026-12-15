package com.lockin.music.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioFormatFormatterTest {

    @Test
    fun formatBadge_opusWithBitrateAndSampleRate() {
        val badge = AudioFormatFormatter.formatBadge("audio/opus", 160_000, 48_000)
        assertEquals("OPUS • 160 kbps • 48.0 kHz", badge)
    }

    @Test
    fun formatBadge_webmYouTubeContainer() {
        val badge = AudioFormatFormatter.formatBadge("video/webm", 0, 48_000)
        assertEquals("WEBM / OPUS • 48.0 kHz", badge)
    }

    @Test
    fun formatBadge_flacAndMp3() {
        assertEquals("FLAC • 980 kbps", AudioFormatFormatter.formatBadge("audio/flac", 980_000, 0))
        assertEquals("MP3 • 320 kbps", AudioFormatFormatter.formatBadge("audio/mpeg", 320_000, 0))
    }

    @Test
    fun formatDuration_handlesMinutesAndHours() {
        assertEquals("00:00", AudioFormatFormatter.formatDuration(0L))
        assertEquals("04:17", AudioFormatFormatter.formatDuration(257_000L))
        assertEquals("1:02:05", AudioFormatFormatter.formatDuration(3_725_000L))
    }
}
