package com.lockin.music.update

object VersionComparator {

    const val ONE_DAY_MS: Long = 24L * 60L * 60L * 1000L

    fun shouldCheckNow(
        lastCheckMs: Long,
        nowMs: Long,
        intervalMs: Long = ONE_DAY_MS
    ): Boolean {
        if (lastCheckMs <= 0L) return true
        return (nowMs - lastCheckMs) >= intervalMs
    }

    fun isNewerVersion(current: String, remote: String): Boolean {
        val curParts = parseVersion(current) ?: return false
        val remParts = parseVersion(remote) ?: return false
        val maxLen = maxOf(curParts.size, remParts.size)
        for (i in 0 until maxLen) {
            val c = curParts.getOrElse(i) { 0 }
            val r = remParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseVersion(raw: String): List<Int>? {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
            .trim()
        if (cleaned.isEmpty()) return null
        val parts = cleaned.split(".")
        val numbers = parts.map { it.toIntOrNull() ?: return null }
        return if (numbers.isEmpty()) null else numbers
    }
}
