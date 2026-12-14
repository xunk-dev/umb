package com.umbra.browser.web

import java.util.zip.Adler32

internal class PushPlan(val id: String, private val bytes: ByteArray, private val fn: String = "load") {
    val total: Int = (bytes.size + CHUNK - 1) / CHUNK
    val sum: Long = Adler32().also { it.update(bytes) }.value

    fun script(index: Int, encode: (ByteArray, Int, Int) -> String): String {
        val from = index * CHUNK
        val length = minOf(CHUNK, bytes.size - from)
        val data = encode(bytes, from, length)
        return "(window.__mx&&window.__mx.$fn(${AdapterScript.quote(id)},$index,$total,'$data',${bytes.size},$sum))||'nohook'"
    }

    companion object {
        const val CHUNK = 98304
    }
}
