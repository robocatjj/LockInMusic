package com.lockin.music.data

import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

object WaveformGenerator {
    fun generate(seedKey: Long, barCount: Int = 68): List<Float> {
        val rng = Random(seedKey)
        val phase1 = rng.nextFloat() * 6.28f
        val phase2 = rng.nextFloat() * 6.28f
        return List(barCount) { index ->
            val t = index.toFloat() / barCount.toFloat()
            val wave1 = abs(sin(t * 7.5f + phase1))
            val wave2 = abs(sin(t * 16.0f + phase2)) * 0.45f
            val jitter = rng.nextFloat() * 0.25f
            val envelope = 0.35f + 0.65f * sin(t * Math.PI.toFloat())
            ((wave1 * 0.45f + wave2 + jitter) * envelope).coerceIn(0.16f, 1.0f)
        }
    }
}
