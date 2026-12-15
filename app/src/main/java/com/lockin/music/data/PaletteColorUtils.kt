package com.lockin.music.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object PaletteColorUtils {

    private const val DEFAULT_ICE_CYAN = 0xFF7CE8F5.toInt()

    fun normalizeAccentRgb(rgb: Int): Int {
        val r = ((rgb ushr 16) and 0xFF) / 255f
        val g = ((rgb ushr 8) and 0xFF) / 255f
        val b = (rgb and 0xFF) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC
        val l = (maxC + minC) / 2f
        val s = if (delta == 0f) 0f else delta / (1f - abs(2f * l - 1f))

        if (s < 0.16f) {
            return DEFAULT_ICE_CYAN
        }

        val h = when {
            delta == 0f -> 0f
            maxC == r -> ((g - b) / delta) % 6f
            maxC == g -> (b - r) / delta + 2f
            else -> (r - g) / delta + 4f
        }.let { raw ->
            val deg = raw * 60f
            if (deg < 0f) deg + 360f else deg
        }

        val normS = s.coerceIn(0.55f, 0.88f)
        val normL = l.coerceIn(0.68f, 0.80f)
        return hslToRgb(h, normS, normL)
    }

    private fun hslToRgb(h: Float, s: Float, l: Float): Int {
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val r = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
