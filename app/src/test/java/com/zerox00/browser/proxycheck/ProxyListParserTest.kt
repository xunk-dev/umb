package com.zerox00.browser.proxycheck

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyListParserTest {
    private fun one(text: String): ProxyEntry = ProxyListParser.parse(text).entries.single()

    @Test
    fun readsPlainHostAndPort() {
        val entry = one("1.2.3.4:8080")
        assertNull(entry.kind)
        assertEquals("1.2.3.4", entry.host)
        assertEquals(8080, entry.port)
    }

    @Test
    fun readsSchemeAndPercentEncodedLogin() {
        val entry = one("socks5://user:pa%40ss@1.2.3.4:1080")
        assertEquals(ProxyKind.SOCKS5, entry.kind)
        assertEquals("user", entry.user)
        assertEquals("pa@ss", entry.pass)
    }

    @Test
    fun readsTheThreeLoginLayouts() {
        for (text in listOf("1.2.3.4:8080:user:pass", "user:pass@1.2.3.4:8080", "1.2.3.4:8080@user:pass", "user:pass:1.2.3.4:8080")) {
            val entry = one(text)
            assertEquals(text, "1.2.3.4", entry.host)
            assertEquals(text, 8080, entry.port)
            assertEquals(text, "user", entry.user)
            assertEquals(text, "pass", entry.pass)
        }
    }

    @Test
    fun readsSeparatedFieldsAndTypeWords() {
        assertEquals(ProxyKind.SOCKS5, one("1.2.3.4,8080,socks5,US").kind)
        assertEquals(8080, one("1.2.3.4 8080").port)
        assertEquals(1080, one("SOCKS5 1.2.3.4 1080").port)
        assertEquals("proxy.example.com", one("http://proxy.example.com:3128/").host)
    }

    @Test
    fun readsIpv6InBrackets() {
        val entry = one("[2001:db8::1]:8080")
        assertEquals("2001:db8::1", entry.host)
        assertEquals(8080, entry.port)
    }

    @Test
    fun readsSeveralProxiesOnOneLine() {
        assertEquals(2, ProxyListParser.parse("1.2.3.4:8080 5.6.7.8:3128").entries.size)
    }

    @Test
    fun rejectsThingsThatAreNotProxies() {
        for (text in listOf("999.1.1.1:80", "hello world", "host:port", "admin:1234", "1.2.3.4:70000")) {
            assertTrue(text, ProxyListParser.parse(text).entries.isEmpty())
        }
    }

    @Test
    fun skipsCommentsAndCountsDuplicates() {
        val parsed = ProxyListParser.parse("# list\n1.1.1.1:80\n\n1.1.1.1:80\nnot a proxy\nsocks4://2.2.2.2:1080\n")
        assertEquals(2, parsed.entries.size)
        assertEquals(1, parsed.skipped)
        assertEquals(1, parsed.duplicates)
    }

    @Test
    fun readsJsonLists() {
        val parsed = ProxyListParser.parse("[{\"ip\":\"1.2.3.4\",\"port\":\"8080\",\"protocols\":[\"socks5\"]},{\"ip\":\"5.6.7.8\",\"port\":3128}]")
        assertEquals(2, parsed.entries.size)
        assertEquals(ProxyKind.SOCKS5, parsed.entries[0].kind)
        assertNull(parsed.entries[1].kind)
        assertEquals(3128, parsed.entries[1].port)
    }

    @Test
    fun writesLoginWithEscapes() {
        val entry = ProxyEntry(ProxyKind.SOCKS5, "1.2.3.4", 1080, "us@er", "p:ss")
        assertEquals("socks5://us%40er:p%3Ass@1.2.3.4:1080", entry.url())
    }
}
