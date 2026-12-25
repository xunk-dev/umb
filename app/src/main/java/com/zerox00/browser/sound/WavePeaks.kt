package com.zerox00.browser.sound

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

class PeakBins(private val bins: Int, private val durationUs: Long) {
    private val peaks = FloatArray(bins)

    fun add(startUs: Long, samples: ShortArray, count: Int, rate: Int, channels: Int) {
        if (rate <= 0 || channels <= 0 || durationUs <= 0L) return
        val frames = count / channels
        for (frame in 0 until frames) {
            val timeUs = startUs + frame * 1_000_000L / rate
            val bin = (timeUs * bins / durationUs).toInt().coerceIn(0, bins - 1)
            var top = 0
            for (channel in 0 until channels) top = maxOf(top, abs(samples[frame * channels + channel].toInt()))
            val level = top / 32768f
            if (level > peaks[bin]) peaks[bin] = level
        }
    }

    fun result(): FloatArray = WavePeaks.normalize(peaks)
}

object WavePeaks {
    const val BINS = 72

    fun normalize(raw: FloatArray): FloatArray {
        val top = raw.maxOrNull() ?: 0f
        if (top <= 0f) return FloatArray(raw.size)
        return FloatArray(raw.size) { sqrt(raw[it] / top) }
    }

    fun encode(peaks: FloatArray): ByteArray =
        ByteArray(peaks.size) { (peaks[it].coerceIn(0f, 1f) * 255f).roundToInt().toByte() }

    fun decode(bytes: ByteArray): FloatArray =
        FloatArray(bytes.size) { (bytes[it].toInt() and 0xFF) / 255f }

    fun flat(size: Int = BINS): FloatArray = FloatArray(size) { 0.08f }

    fun ticks(size: Int = BINS): FloatArray = FloatArray(size) { if (it % 3 == 0) 0.2f else 0.1f }
}
