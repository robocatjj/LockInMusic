package com.lockin.music.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientLogicTest {

    @Test
    fun sleepTimerFade_returnsFullVolumeAboveWindowAndFadesToZero() {
        assertEquals(1.0f, SleepTimerMath.computeFadeVolume(30_000L), 0.001f)
        assertEquals(1.0f, SleepTimerMath.computeFadeVolume(15_000L), 0.001f)
        assertEquals(0.5f, SleepTimerMath.computeFadeVolume(7_500L), 0.01f)
        assertEquals(0.0f, SleepTimerMath.computeFadeVolume(0L), 0.001f)
    }

    @Test
    fun equalizerPresets_allHaveFiveBandsInValidRange() {
        assertEquals(4, EqualizerPresets.all.size)
        EqualizerPresets.all.forEach { preset ->
            assertEquals(5, preset.bands.size)
            assertTrue(preset.bass in -1f..1f)
            assertTrue(preset.treble in -1f..1f)
            preset.bands.forEach { band ->
                assertTrue(band in -1f..1f)
            }
        }
    }

    @Test
    fun waveformGenerator_isDeterministicAndBounded() {
        val a = WaveformGenerator.generate(12345L)
        val b = WaveformGenerator.generate(12345L)
        assertEquals(68, a.size)
        assertEquals(a, b)
        assertTrue(a.all { it in 0.16f..1.0f })
    }
}
