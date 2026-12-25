package com.zerox00.browser.proxycheck

import org.junit.Assert.assertEquals
import org.junit.Test

class ProxyTextTest {
    private val sample = "1.2.3.4:80\n5.6.7.8:81\n"

    @Test
    fun decodesUtf8WithBom() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + sample.toByteArray(Charsets.UTF_8)
        assertEquals(sample, ProxyText.decode(bytes))
    }

    @Test
    fun decodesUtf16WithBom() {
        val bytes = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + sample.toByteArray(Charsets.UTF_16LE)
        assertEquals(sample, ProxyText.decode(bytes))
    }

    @Test
    fun decodesUtf16WithoutBom() {
        assertEquals(sample, ProxyText.decode(sample.toByteArray(Charsets.UTF_16LE)))
        assertEquals(sample, ProxyText.decode(sample.toByteArray(Charsets.UTF_16BE)))
    }

    @Test
    fun fallsBackToSingleByteText() {
        val bytes = "caf\u00e9".toByteArray(Charsets.ISO_8859_1)
        assertEquals("caf\u00e9", ProxyText.decode(bytes))
    }
}
