package com.zerox00.browser.sound

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class WavePeaksTest {
    @Test
    fun binsFollowTimeAndNormalizeToTheLoudest() {
        val bins = PeakBins(2, 2_000_000L)
        bins.add(0L, ShortArray(1000) { 16384 }, 1000, 1000, 1)
        bins.add(1_000_000L, ShortArray(1000) { -8192 }, 1000, 1000, 1)
        val result = bins.result()
        assertEquals(1f, result[0], 0.001f)
        assertEquals(0.7071f, result[1], 0.001f)
    }

    @Test
    fun loudestChannelCounts() {
        val bins = PeakBins(1, 1_000_000L)
        bins.add(0L, shortArrayOf(100, 20000, 50, -30000), 4, 2, 2)
        assertEquals(1f, bins.result()[0], 0.001f)
    }

    @Test
    fun lateTimestampsLandInTheLastBin() {
        val bins = PeakBins(4, 1_000_000L)
        bins.add(5_000_000L, shortArrayOf(1000), 1, 1000, 1)
        val result = bins.result()
        assertEquals(0f, result[0], 0f)
        assertEquals(1f, result[3], 0.001f)
    }

    @Test
    fun silenceStaysFlat() {
        val bins = PeakBins(3, 1_000_000L)
        bins.add(0L, ShortArray(30), 30, 30, 1)
        assertArrayEquals(floatArrayOf(0f, 0f, 0f), bins.result(), 0f)
    }

    @Test
    fun badFormatIsIgnored() {
        val bins = PeakBins(2, 1_000_000L)
        bins.add(0L, ShortArray(10) { 9000 }, 10, 0, 1)
        bins.add(0L, ShortArray(10) { 9000 }, 10, 1000, 0)
        assertArrayEquals(floatArrayOf(0f, 0f), bins.result(), 0f)
    }

    @Test
    fun encodeAndDecodeRoundTrip() {
        val peaks = floatArrayOf(0f, 0.25f, 0.5f, 1f, 1.4f, -1f)
        val back = WavePeaks.decode(WavePeaks.encode(peaks))
        assertEquals(peaks.size, back.size)
        assertEquals(0f, back[0], 0f)
        assertEquals(0.25f, back[1], 1f / 255f)
        assertEquals(1f, back[3], 0f)
        assertEquals(1f, back[4], 0f)
        assertEquals(0f, back[5], 0f)
    }

    @Test
    fun placeholdersHaveTheRightSize() {
        assertEquals(WavePeaks.BINS, WavePeaks.flat().size)
        assertEquals(WavePeaks.BINS, WavePeaks.ticks().size)
        assertEquals(0.2f, WavePeaks.ticks()[0], 0f)
        assertEquals(0.1f, WavePeaks.ticks()[1], 0f)
    }
}
