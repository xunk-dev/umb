package com.zerox00.browser.ghost

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GhostRotationTest {
    private val day = GhostRotation.DAY_MS

    @Test
    fun offNeverRotates() {
        assertFalse(GhostRotation.due(1000L, 1000L + 400 * day, 0))
    }

    @Test
    fun notDueBeforeTheTimeHasPassed() {
        assertFalse(GhostRotation.due(1000L, 1000L + 6 * day, 7))
    }

    @Test
    fun dueExactlyWhenTheTimeHasPassed() {
        assertTrue(GhostRotation.due(1000L, 1000L + 7 * day, 7))
        assertTrue(GhostRotation.due(1000L, 1000L + 40 * day, 30))
    }

    @Test
    fun aMissingStampIsNeverDue() {
        assertFalse(GhostRotation.due(0L, 99 * day, 1))
    }

    @Test
    fun aClockSetBackIsNeverDue() {
        assertFalse(GhostRotation.due(5 * day, 2 * day, 1))
    }
}
