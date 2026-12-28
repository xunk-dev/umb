package com.zerox00.browser.sites

import java.nio.charset.Charset

internal object PageText {
    private const val SNIFF = 4096
    private val DECLARED = Regex("charset\\s*=\\s*[\"']?\\s*([A-Za-z0-9_:.\\-]+)", RegexOption.IGNORE_CASE)

    fun decode(bytes: ByteArray, contentType: String?): String {
        val head = String(bytes, 0, minOf(bytes.size, SNIFF), Charsets.ISO_8859_1)
        val charset = charsetIn(contentType.orEmpty()) ?: charsetIn(head) ?: Charsets.UTF_8
        return String(bytes, charset)
    }

    private fun charsetIn(text: String): Charset? {
        val name = DECLARED.find(text)?.groupValues?.get(1) ?: return null
        return try {
            Charset.forName(name)
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
