package com.lockin.music.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteColorUtilsTest {

    @Test
    fun normalizeAccentRgb_monochromeReturnsIceCyan() {
        val grey = 0xFF6B6B6B.toInt()
        val darkGrey = 0xFF1A1A1A.toInt()
        assertEquals(0xFF7CE8F5.toInt(), PaletteColorUtils.normalizeAccentRgb(grey))
        assertEquals(0xFF7CE8F5.toInt(), PaletteColorUtils.normalizeAccentRgb(darkGrey))
    }

    @Test
    fun normalizeAccentRgb_darkColorIsLiftedToHighContrast() {
        val darkBlue = 0xFF0E1B4D.toInt()
        val normalized = PaletteColorUtils.normalizeAccentRgb(darkBlue)
        val r = (normalized ushr 16) and 0xFF
        val g = (normalized ushr 8) and 0xFF
        val b = normalized and 0xFF
        assertTrue("Expected bright lifted color, got ($r, $g, $b)", maxOf(r, g, b) > 170)
    }
}
