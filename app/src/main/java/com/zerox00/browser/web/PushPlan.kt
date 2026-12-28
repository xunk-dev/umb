package com.zerox00.browser.web

import java.io.File
import java.io.RandomAccessFile
import java.util.zip.Adler32

internal class Slice(val data: ByteArray, val from: Int)

internal class PushSource(val size: Long, val read: (Long, Int) -> Slice) {
    companion object {
        fun of(bytes: ByteArray) = PushSource(bytes.size.toLong()) { from, _ -> Slice(bytes, from.toInt()) }

        fun of(file: File) = PushSource(file.length()) { from, length ->
            RandomAccessFile(file, "r").use {
                val data = ByteArray(length)
                it.seek(from)
                it.readFully(data)
                Slice(data, 0)
            }
        }
    }
}

internal class PushPlan(val id: String, private val source: PushSource, private val fn: String = "load") {
    constructor(id: String, bytes: ByteArray, fn: String = "load") : this(id, PushSource.of(bytes), fn)

    val total: Int = ((source.size + CHUNK - 1) / CHUNK).toInt()
    private val running = Adler32()
    val sum: Long get() = running.value

    fun script(index: Int, encode: (ByteArray, Int, Int) -> String): String {
        val from = index.toLong() * CHUNK
        val length = minOf(CHUNK.toLong(), source.size - from).toInt()
        val slice = source.read(from, length)
        if (index == 0) running.reset()
        running.update(slice.data, slice.from, length)
        val data = encode(slice.data, slice.from, length)
        return "(window.__mx&&window.__mx.$fn(${AdapterScript.quote(id)},$index,$total,'$data',${source.size},$sum))||'nohook'"
    }

    companion object {
        const val CHUNK = 98304
    }
}
