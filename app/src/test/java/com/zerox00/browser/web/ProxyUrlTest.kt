package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyUrlTest {
    @Test
    fun acceptsTheFourSchemes() {
        assertEquals("http://10.0.0.1:8080", ProxyUrl.parse("http://10.0.0.1:8080"))
        assertEquals("https://proxy.example.com:443", ProxyUrl.parse(" https://proxy.example.com:443 "))
        assertEquals("socks5://127.0.0.1:9050", ProxyUrl.parse("SOCKS5://127.0.0.1:9050"))
        assertEquals("socks://host:1080", ProxyUrl.parse("socks://host:1080"))
    }

    @Test
    fun acceptsBracketedIpv6() {
        assertEquals("socks5://[::1]:9050", ProxyUrl.parse("socks5://[::1]:9050"))
    }

    @Test
    fun rejectsBadInput() {
        assertNull(ProxyUrl.parse(""))
        assertNull(ProxyUrl.parse("10.0.0.1:8080"))
        assertNull(ProxyUrl.parse("ftp://host:21"))
        assertNull(ProxyUrl.parse("http://host"))
        assertNull(ProxyUrl.parse("http://host:0"))
        assertNull(ProxyUrl.parse("http://host:70000"))
        assertNull(ProxyUrl.parse("http://user:pass@host:8080"))
        assertNull(ProxyUrl.parse("http://host:8080/path"))
    }

    @Test
    fun splitGivesSchemeHostAndPort() {
        assertEquals(ProxyParts("http", "proxy.example.com", 8080), ProxyUrl.split(" HTTP://Proxy.Example.com:8080 "))
        assertEquals(ProxyParts("socks5", "::1", 9050), ProxyUrl.split("socks5://[::1]:9050"))
        assertTrue(ProxyUrl.split("socks://h:1080")!!.socks)
        assertFalse(ProxyUrl.split("https://h:443")!!.socks)
    }

    @Test
    fun splitRejectsWhatParseRejects() {
        assertNull(ProxyUrl.split("http://user:pass@host:8080"))
        assertNull(ProxyUrl.split("http://host:70000"))
        assertNull(ProxyUrl.split("host:8080"))
    }
}
