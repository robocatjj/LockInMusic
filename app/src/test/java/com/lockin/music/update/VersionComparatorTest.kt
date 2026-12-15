package com.lockin.music.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun isNewerVersion_detectsNewerSemanticVersions() {
        assertTrue(VersionComparator.isNewerVersion("1.0.0", "v1.0.1"))
        assertTrue(VersionComparator.isNewerVersion("1.0.0", "1.1.0"))
        assertTrue(VersionComparator.isNewerVersion("1.2.9", "2.0.0"))
        assertTrue(VersionComparator.isNewerVersion("1.0", "1.0.1"))
    }

    @Test
    fun isNewerVersion_returnsFalseForEqualOrOlderOrInvalid() {
        assertFalse(VersionComparator.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewerVersion("1.0.0", "v1.0.0"))
        assertFalse(VersionComparator.isNewerVersion("1.2.0", "1.1.9"))
        assertFalse(VersionComparator.isNewerVersion("1.0.0", "invalid-tag"))
    }

    @Test
    fun shouldCheckNow_respects24HourInterval() {
        val t0 = 1_000_000_000L
        assertTrue(VersionComparator.shouldCheckNow(0L, t0))
        assertFalse(VersionComparator.shouldCheckNow(t0, t0 + 3_600_000L))
        assertTrue(VersionComparator.shouldCheckNow(t0, t0 + VersionComparator.ONE_DAY_MS))
    }
}
