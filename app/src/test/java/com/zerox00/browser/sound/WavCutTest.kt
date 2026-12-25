package com.zerox00.browser.sound

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WavCutTest {
    private fun wav(frames: Int, rate: Int = 1000, format: Int = 1, extra: ByteArray = ByteArray(0)): ByteArray {
        val data = ByteArray(frames * 2) { (it % 100).toByte() }
        val out = ByteBuffer.allocate(44 + extra.size + data.size).order(ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray()).putInt(36 + data.size).put("WAVE".toByteArray())
        out.put("fmt ".toByteArray()).putInt(16).putShort(format.toShort()).putShort(1).putInt(rate)
        out.putInt(rate * 2).putShort(2).putShort(16)
        out.put(extra)
        out.put("data".toByteArray()).putInt(data.size).put(data)
        return out.array()
    }

    private fun dataOf(wav: ByteArray): ByteArray = wav.copyOfRange(44, wav.size)

    @Test
    fun keepsOnlyTheRequestedRange() {
        val source = wav(1000)
        val cut = WavCut.cut(source, 200, 700)
        assertNotNull(cut)
        assertEquals(44 + 500 * 2, cut!!.size)
        assertArrayEquals(dataOf(source).copyOfRange(400, 1400), dataOf(cut))
    }

    @Test
    fun headerSizesMatchTheNewLength() {
        val cut = WavCut.cut(wav(1000), 100, 300)!!
        val buffer = ByteBuffer.wrap(cut).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(cut.size - 8, buffer.getInt(4))
        assertEquals(400, buffer.getInt(40))
        assertEquals(1000, buffer.getInt(24))
    }

    @Test
    fun zeroEndMeansUntilTheEnd() {
        val source = wav(1000)
        val cut = WavCut.cut(source, 500, 0)!!
        assertArrayEquals(dataOf(source).copyOfRange(1000, 2000), dataOf(cut))
    }

    @Test
    fun wholeFileOrEmptyRangeIsNotCut() {
        val source = wav(1000)
        assertNull(WavCut.cut(source, 0, 0))
        assertNull(WavCut.cut(source, 0, 1000))
        assertNull(WavCut.cut(source, 600, 600))
        assertNull(WavCut.cut(source, 700, 300))
    }

    @Test
    fun rangePastTheEndIsClamped() {
        val source = wav(1000)
        val cut = WavCut.cut(source, 800, 5000)!!
        assertArrayEquals(dataOf(source).copyOfRange(1600, 2000), dataOf(cut))
    }

    @Test
    fun compressedOrBrokenFilesAreLeftAlone() {
        assertNull(WavCut.cut(wav(1000, format = 2), 100, 300))
        assertNull(WavCut.cut(ByteArray(10), 100, 300))
        assertNull(WavCut.cut("not a wav file at all".toByteArray(), 100, 300))
    }

    @Test
    fun skipsChunksBeforeData() {
        val extra = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
            .put("LIST".toByteArray()).putInt(4).put("abcd".toByteArray()).array()
        val source = wav(1000, extra = extra)
        val cut = WavCut.cut(source, 100, 300)!!
        assertEquals(44 + 400, cut.size)
        assertArrayEquals(source.copyOfRange(56 + 200, 56 + 600), dataOf(cut))
    }
}
