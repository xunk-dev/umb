package com.zerox00.browser.proxycheck

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProxyExportTest {
    private fun outcome(kind: ProxyKind, ms: Int, user: String = "") =
        CheckOutcome(ProxyEntry(kind, "1.2.3.4", 80 + ms, user, ""), null, 10, 20, ms, 1, 1)

    @Test
    fun keepsOnlyTheFastOnes() {
        val all = listOf(outcome(ProxyKind.HTTP, 200), outcome(ProxyKind.HTTP, 900), outcome(ProxyKind.HTTP, 2500))
        assertEquals(3, ProxyExport.pick(all, null).size)
        assertEquals(2, ProxyExport.pick(all, 1000).size)
    }

    @Test
    fun writesOneProxyPerLine() {
        val text = ProxyExport.text(listOf(outcome(ProxyKind.HTTP, 1), outcome(ProxyKind.SOCKS5, 2)))
        assertEquals("http://1.2.3.4:81\nsocks5://1.2.3.4:82\n", text)
    }

    @Test
    fun offersOnlyWhatTheAppCanUse() {
        assertEquals("http://1.2.3.4:81", ProxyExport.appUrl(outcome(ProxyKind.HTTP, 1)))
        assertNull(ProxyExport.appUrl(outcome(ProxyKind.SOCKS4, 1)))
        assertNull(ProxyExport.appUrl(outcome(ProxyKind.SOCKS5, 1, "user")))
    }
}
