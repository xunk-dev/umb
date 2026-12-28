package com.zerox00.browser.web

import java.io.IOException
import java.net.URL
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ProxyRouteTest {
    @After
    fun reset() = ProxyRoute.expect(false)

    @Test
    fun offMeansDirectAndNeverBlocking() {
        ProxyRoute.expect(false)
        assertFalse(ProxyRoute.blocking())
        assertEquals("example.com", ProxyRoute.open(URL("https://example.com/a")).url.host)
    }

    @Test
    fun onWithoutAnActiveRouteBlocksAndRefusesDirectConnections() {
        ProxyRoute.expect(true)
        assertTrue(ProxyRoute.blocking())
        try {
            ProxyRoute.open(URL("https://example.com/a"))
            fail("a direct connection was opened while the proxy was wanted but not active")
        } catch (e: IOException) {
            assertTrue(e.message.orEmpty().contains("proxy"))
        }
    }

    @Test
    fun anActiveRouteStopsBlocking() {
        ProxyRoute.expect(true)
        ProxyRoute.use(ProxyParts("socks5", "127.0.0.1", 9050), null)
        assertFalse(ProxyRoute.blocking())
        assertEquals("example.com", ProxyRoute.open(URL("https://example.com/a")).url.host)
    }

    @Test
    fun anHttpsProxyIsReachedThroughALoopbackRelay() {
        ProxyRoute.expect(true)
        ProxyRoute.use(ProxyParts("https", "127.0.0.1", 9), null)
        assertTrue(ProxyRoute.active())
    }

    @Test
    fun turningItOffForgetsTheRoute() {
        ProxyRoute.expect(true)
        ProxyRoute.use(ProxyParts("http", "10.0.0.1", 8080), null)
        ProxyRoute.expect(false)
        ProxyRoute.expect(true)
        assertTrue(ProxyRoute.blocking())
    }

    @Test
    fun activeOnlyWhenWantedAndRouted() {
        ProxyRoute.expect(false)
        assertFalse(ProxyRoute.active())
        ProxyRoute.expect(true)
        assertFalse(ProxyRoute.active())
        ProxyRoute.use(ProxyParts("http", "10.0.0.1", 8080), null)
        assertTrue(ProxyRoute.active())
    }
}
