package com.zerox00.browser.proxycheck

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

internal object ProxyText {
    const val MAX_BYTES = 32 * 1024 * 1024

    fun read(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (out.size() < MAX_BYTES) {
            val count = input.read(buffer)
            if (count < 0) break
            out.write(buffer, 0, count)
        }
        return out.toByteArray()
    }

    fun decode(bytes: ByteArray): String {
        if (starts(bytes, 0xEF, 0xBB, 0xBF)) return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        if (starts(bytes, 0xFF, 0xFE)) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        if (starts(bytes, 0xFE, 0xFF)) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        wide(bytes)?.let { return String(bytes, it) }
        return strictUtf8(bytes) ?: String(bytes, Charsets.ISO_8859_1)
    }

    private fun starts(bytes: ByteArray, vararg prefix: Int): Boolean {
        if (bytes.size < prefix.size) return false
        return prefix.indices.all { (bytes[it].toInt() and 0xFF) == prefix[it] }
    }

    private fun wide(bytes: ByteArray): Charset? {
        val sample = minOf(bytes.size, 4096)
        if (sample < 4) return null
        var even = 0
        var odd = 0
        for (i in 0 until sample) {
            if (bytes[i].toInt() != 0) continue
            if (i % 2 == 0) even++ else odd++
        }
        return when {
            odd * 4 >= sample && even * 16 < odd -> Charsets.UTF_16LE
            even * 4 >= sample && odd * 16 < even -> Charsets.UTF_16BE
            else -> null
        }
    }

    private fun strictUtf8(bytes: ByteArray): String? = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (e: CharacterCodingException) {
        null
    }
}
