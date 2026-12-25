package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Test

class FileNameTest {
    private fun choose(disposition: String?, url: String, type: String?) = FileName.choose(
        disposition,
        url,
        type,
        { mapOf("application/pdf" to "pdf", "text/plain" to "txt")[it] },
        { mapOf("pdf" to "application/pdf", "txt" to "text/plain")[it] },
    )

    @Test
    fun wideNameWinsAndIsDecoded() {
        val header = "attachment; filename=\"a.txt\"; filename*=UTF-8''%D9%85%20+.pdf"
        assertEquals("\u0645 +.pdf" to "application/pdf", choose(header, "https://a.test/x", null))
    }

    @Test
    fun quotedNameKeepsSemicolonsAndLosesPaths() {
        val header = "attachment; filename=\"../../a;b.txt\""
        assertEquals("_.._a;b.txt", choose(header, "https://a.test/x", null).first)
    }

    @Test
    fun urlAndTypeFillTheGaps() {
        assertEquals("get.pdf" to "application/pdf", choose(null, "https://a.test/get?t=1", "application/pdf; q=1"))
        assertEquals("file" to FileName.BINARY, choose(null, "https://a.test/", null))
        assertEquals("a.zzz" to FileName.BINARY, choose(null, "https://a.test/a.zzz", "text/plain"))
    }

    @Test
    fun longNamesKeepTheirEnding() {
        val name = FileName.clean("x".repeat(300) + ".apk")
        assertEquals(120, name.length)
        assertEquals("apk", FileName.extension(name))
    }
}
