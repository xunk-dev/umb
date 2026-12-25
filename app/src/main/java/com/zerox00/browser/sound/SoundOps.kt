package com.zerox00.browser.sound

import kotlin.math.log10
import java.util.Locale
import kotlin.math.roundToInt

object SoundOps {
    const val MIN_GAIN = 10
    const val MAX_GAIN = 200
    const val MIN_TRIM_MS = 300L
    const val GAIN_STEP = 5

    fun rename(list: List<SoundEntry>, id: String, name: String): List<SoundEntry> {
        val clean = name.trim()
        if (clean.isEmpty()) return list
        return list.map { if (it.id == id) it.copy(name = clean) else it }
    }

    fun remove(list: List<SoundEntry>, id: String): List<SoundEntry> = list.filter { it.id != id }

    fun setGain(list: List<SoundEntry>, id: String, value: Int): List<SoundEntry> =
        list.map { if (it.id == id) it.copy(gain = value.coerceIn(MIN_GAIN, MAX_GAIN)) else it }

    fun gainAt(fraction: Float): Int =
        ((fraction.coerceIn(0f, 1f) * MAX_GAIN / GAIN_STEP).roundToInt() * GAIN_STEP).coerceIn(MIN_GAIN, MAX_GAIN)

    fun boostMillibels(gain: Int): Int =
        if (gain <= 100) 0 else (2000.0 * log10(gain.coerceAtMost(MAX_GAIN) / 100.0)).roundToInt()

    fun successor(list: List<SoundEntry>, activeId: String, removedId: String): SoundEntry? =
        if (removedId != activeId) null else list.firstOrNull { it.id != removedId }

    fun setTrim(list: List<SoundEntry>, id: String, startMs: Long, endMs: Long): List<SoundEntry> =
        list.map { if (it.id == id) trimmed(it, startMs, endMs) else it }

    private fun trimmed(entry: SoundEntry, startMs: Long, endMs: Long): SoundEntry {
        if (!entry.canTrim) return entry
        val start = startMs.coerceIn(0L, entry.durationMs - MIN_TRIM_MS)
        val end = endMs.coerceIn(start + MIN_TRIM_MS, entry.durationMs)
        if (start == 0L && end == entry.durationMs) return entry.copy(trimStartMs = 0, trimEndMs = 0)
        return entry.copy(trimStartMs = start, trimEndMs = end)
    }

    fun withDuration(list: List<SoundEntry>, id: String, durationMs: Long): List<SoundEntry> =
        list.map { if (it.id == id && it.durationMs != durationMs) it.copy(durationMs = durationMs, trimStartMs = 0, trimEndMs = 0) else it }

    fun durationLabel(ms: Long): String {
        val tenths = ms.coerceAtLeast(0L) / 100L
        val minutes = tenths / 600L
        val seconds = (tenths % 600L) / 10.0
        return String.format(Locale.ROOT, "%d:%04.1f", minutes, seconds)
    }

    fun newId(now: Long, taken: Set<String>): String {
        var candidate = now
        while ("s$candidate" in taken) candidate++
        return "s$candidate"
    }

    fun sizeLabel(bytes: Long): String {
        if (bytes < 1024L * 1024L) return "${maxOf(1L, bytes / 1024L)} KB"
        return String.format(Locale.ROOT, "%.1f MB", bytes / 1048576.0)
    }
}
