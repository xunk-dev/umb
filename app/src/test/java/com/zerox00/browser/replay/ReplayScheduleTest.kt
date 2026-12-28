package com.zerox00.browser.replay

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayScheduleTest {
    private val utc = TimeZone.getTimeZone("UTC")

    private fun at(day: Int, hour: Int, minute: Int): Long = Calendar.getInstance(utc).apply {
        clear()
        set(2026, Calendar.DECEMBER, day, hour, minute, 0)
    }.timeInMillis

    @Test
    fun theNextRunIsLaterTodayWhenTheTimeHasNotPassed() {
        assertEquals(at(11, 12, 0), ReplayClock.nextRun(at(11, 10, 0), 12, 0, utc))
    }

    @Test
    fun theNextRunIsTomorrowWhenTheTimeHasPassedOrIsNow() {
        assertEquals(at(12, 9, 30), ReplayClock.nextRun(at(11, 10, 0), 9, 30, utc))
        assertEquals(at(12, 12, 0), ReplayClock.nextRun(at(11, 12, 0), 12, 0, utc))
    }

    @Test
    fun jitterMovesTheRunLater() {
        assertEquals(at(11, 12, 5), ReplayClock.nextRun(at(11, 10, 0), 12, 0, utc, 5))
    }

    @Test
    fun outOfRangeTimesAreClamped() {
        assertEquals(at(11, 23, 59), ReplayClock.nextRun(at(11, 10, 0), 40, 99, utc))
    }

    @Test
    fun aDisabledScheduleIsNeverDue() {
        val off = ReplaySchedule("id", 9, 30, false)
        assertFalse(ReplayClock.due(at(10, 9, 30), at(30, 9, 30), off, utc))
    }

    @Test
    fun anEnabledScheduleIsDueOnceTheNextRunTimeArrives() {
        val on = ReplaySchedule("id", 9, 30, true)
        val last = at(11, 9, 30)
        assertFalse(ReplayClock.due(last, at(12, 9, 29), on, utc))
        assertTrue(ReplayClock.due(last, at(12, 9, 30), on, utc))
        assertTrue(ReplayClock.due(last, at(15, 8, 0), on, utc))
    }
}
