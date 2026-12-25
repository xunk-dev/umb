package com.zerox00.browser.sound

import java.nio.ByteBuffer
import java.nio.ByteOrder

internal object WavCut {
    private const val FORMAT_PCM = 1
    private const val FORMAT_FLOAT = 3
    private const val FORMAT_EXTENSIBLE = 0xFFFE
    private const val RIFF_HEADER = 12
    private const val CHUNK_HEADER = 8

    private class Layout(val fmt: ByteArray, val rate: Int, val align: Int, val dataAt: Int, val dataSize: Int)

    fun cut(wav: ByteArray, startMs: Long, endMs: Long): ByteArray? {
        val layout = parse(wav) ?: return null
        val frames = layout.dataSize / layout.align
        val from = frameAt(startMs, layout.rate).coerceIn(0L, frames.toLong())
        val to = if (endMs <= 0L) frames.toLong() else frameAt(endMs, layout.rate).coerceIn(0L, frames.toLong())
        if (to <= from || (from == 0L && to == frames.toLong())) return null
        val length = ((to - from) * layout.align).toInt()
        val offset = layout.dataAt + (from * layout.align).toInt()
        return assemble(layout.fmt, wav, offset, length)
    }

    private fun frameAt(ms: Long, rate: Int): Long = ms * rate / 1000L

    private fun parse(wav: ByteArray): Layout? {
        if (wav.size < RIFF_HEADER || !tag(wav, 0, "RIFF") || !tag(wav, 8, "WAVE")) return null
        val buffer = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        var fmt: ByteArray? = null
        var at = RIFF_HEADER
        while (at + CHUNK_HEADER <= wav.size) {
            val size = buffer.getInt(at + 4).toLong() and 0xFFFFFFFFL
            val body = at + CHUNK_HEADER
            if (tag(wav, at, "fmt ")) {
                if (size < 16 || body + size > wav.size) return null
                fmt = wav.copyOfRange(body, body + size.toInt())
            } else if (tag(wav, at, "data")) {
                return layoutOf(fmt, body, minOf(size, (wav.size - body).toLong()).toInt())
            }
            val next = body + size + (size and 1L)
            if (next > wav.size) return null
            at = next.toInt()
        }
        return null
    }

    private fun layoutOf(fmt: ByteArray?, dataAt: Int, dataSize: Int): Layout? {
        if (fmt == null) return null
        val header = ByteBuffer.wrap(fmt).order(ByteOrder.LITTLE_ENDIAN)
        val format = header.getShort(0).toInt() and 0xFFFF
        val rate = header.getInt(4)
        val align = header.getShort(12).toInt() and 0xFFFF
        val supported = format == FORMAT_PCM || format == FORMAT_FLOAT || format == FORMAT_EXTENSIBLE
        if (!supported || rate <= 0 || align <= 0) return null
        return Layout(fmt, rate, align, dataAt, dataSize)
    }

    private fun assemble(fmt: ByteArray, source: ByteArray, offset: Int, length: Int): ByteArray {
        val pad = fmt.size and 1
        val total = RIFF_HEADER + CHUNK_HEADER + fmt.size + pad + CHUNK_HEADER + length
        val out = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray()).putInt(total - CHUNK_HEADER).put("WAVE".toByteArray())
        out.put("fmt ".toByteArray()).putInt(fmt.size).put(fmt)
        if (pad == 1) out.put(0.toByte())
        out.put("data".toByteArray()).putInt(length).put(source, offset, length)
        return out.array()
    }

    private fun tag(bytes: ByteArray, at: Int, name: String): Boolean {
        if (at + 4 > bytes.size) return false
        for (i in 0 until 4) if (bytes[at + i] != name[i].code.toByte()) return false
        return true
    }
}
