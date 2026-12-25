package com.zerox00.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class ProxyFieldsTest {
    @Test
    fun emptyUrlGivesEmptyFields() {
        assertEquals(ProxyFields(), ProxyFields.of(""))
        assertEquals("", ProxyFields().url())
    }

    @Test
    fun urlSplitsIntoSchemeHostAndPort() {
        val fields = ProxyFields.of("socks5://proxy.example.com:1080")
        assertEquals(ProxyFields("socks5", "proxy.example.com", "1080"), fields)
        assertEquals("socks5://proxy.example.com:1080", fields.url())
    }

    @Test
    fun ipv6HostIsBracketedAgain() {
        val fields = ProxyFields.of("http://[2001:db8::1]:8080")
        assertEquals("2001:db8::1", fields.host)
        assertEquals("http://[2001:db8::1]:8080", fields.url())
    }

    @Test
    fun pastingAWholeUrlFillsEveryField() {
        val fields = ProxyFields().withHost("https://10.0.0.2:3128")
        assertEquals(ProxyFields("https", "10.0.0.2", "3128"), fields)
    }

    @Test
    fun plainHostKeepsTheChosenScheme() {
        val fields = ProxyFields("socks", "", "").withHost("host.test")
        assertEquals("host.test", fields.host)
        assertEquals("socks://host.test:", fields.copy(port = "").url())
    }

    @Test
    fun unreadableSavedTextIsKeptAsTyped() {
        val fields = ProxyFields.of("not a proxy")
        assertEquals("not a proxy", fields.host)
        assertEquals("http://not a proxy:", fields.url())
    }

    @Test
    fun rawUrlInTheHostFieldIsPassedThroughUnchanged() {
        val fields = ProxyFields(host = "ftp://x:1")
        assertEquals("ftp://x:1", fields.url())
    }
}
