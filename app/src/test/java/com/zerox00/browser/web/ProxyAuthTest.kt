package com.zerox00.browser.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyAuthTest {
    private val proxy = "http://Proxy.Example.com:8080"

    @Test
    fun matchesTheProxyHostWithOrWithoutPort() {
        assertTrue(ProxyAuth.hostMatches("proxy.example.com", proxy))
        assertTrue(ProxyAuth.hostMatches("PROXY.example.com:8080", proxy))
    }

    @Test
    fun matchesBracketedIpv6() {
        assertTrue(ProxyAuth.hostMatches("[::1]:9050", "http://[::1]:9050"))
        assertTrue(ProxyAuth.hostMatches("[::1]", "http://[::1]:9050"))
    }

    @Test
    fun neverMatchesAnotherHost() {
        assertFalse(ProxyAuth.hostMatches("example.com", proxy))
        assertFalse(ProxyAuth.hostMatches("proxy.example.com.evil.test", proxy))
        assertFalse(ProxyAuth.hostMatches("evilproxy.example.com", proxy))
    }

    @Test
    fun anInvalidProxyAddressMatchesNothing() {
        assertFalse(ProxyAuth.hostMatches("proxy.example.com", "not a proxy"))
        assertFalse(ProxyAuth.hostMatches("", ""))
    }
}
