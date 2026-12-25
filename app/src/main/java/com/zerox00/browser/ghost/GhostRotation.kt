package com.zerox00.browser.ghost

object GhostRotation {
    const val DAY_MS = 86_400_000L

    fun due(last: Long, now: Long, days: Int): Boolean {
        if (days <= 0 || last <= 0L || now < last) return false
        return now - last >= days * DAY_MS
    }
}
