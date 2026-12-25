package com.zerox00.browser.web

internal class NoticeGate(
    private val now: () -> Long,
    private val minGapMs: Long = MIN_GAP_MS,
    private val repeatMs: Long = REPEAT_MS,
) {
    private var lastAt = 0L
    private var seen = false
    private val recent = HashMap<String, Long>()

    fun accept(notice: PageNotice): Boolean {
        val time = now()
        if (seen && time - lastAt < minGapMs) return false
        val key = notice.title + "\u0000" + notice.body
        val before = recent[key]
        if (before != null && time - before < repeatMs) return false
        recent.entries.removeAll { time - it.value >= repeatMs }
        recent[key] = time
        lastAt = time
        seen = true
        return true
    }

    private companion object {
        const val MIN_GAP_MS = 2_000L
        const val REPEAT_MS = 30_000L
    }
}
