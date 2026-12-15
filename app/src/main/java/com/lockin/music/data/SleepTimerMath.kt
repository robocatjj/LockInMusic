package com.lockin.music.data

object SleepTimerMath {
    fun computeFadeVolume(remainingMs: Long, fadeWindowMs: Long = 15_000L): Float {
        if (remainingMs <= 0L) return 0f
        if (fadeWindowMs <= 0L || remainingMs >= fadeWindowMs) return 1f
        return (remainingMs.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
    }
}
