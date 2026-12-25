package com.zerox00.browser.replay

import java.util.Calendar
import java.util.TimeZone

data class ReplaySchedule(val macroId: String, val hour: Int, val minute: Int, val enabled: Boolean)

internal object ReplayClock {
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun nextRun(afterMs: Long, hour: Int, minute: Int, zone: TimeZone, jitterMinutes: Int = 0): Long {
        val cal = Calendar.getInstance(zone)
        cal.timeInMillis = afterMs
        cal.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        cal.set(Calendar.MINUTE, minute.coerceIn(0, 59))
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        var at = cal.timeInMillis + jitterMinutes * 60_000L
        while (at <= afterMs) at += DAY_MS
        return at
    }

    fun due(lastRunMs: Long, nowMs: Long, schedule: ReplaySchedule, zone: TimeZone): Boolean {
        if (!schedule.enabled) return false
        val next = nextRun(lastRunMs, schedule.hour, schedule.minute, zone)
        return nowMs >= next
    }
}
