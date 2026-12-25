package com.zerox00.browser.web

import java.net.Socket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RelayHeadTest {
    private val line = "CONNECT a.com:443 HTTP/1.1\r\n"

    @Test
    fun theAppPassIsReplacedByTheProxyLogin() {
        val head = line + "Proxy-Authorization: Basic pass\r\n\r\n"
        assertEquals(line + "Proxy-Authorization: Basic real\r\n\r\n", RelayHead.swap(head, "Basic pass", "Basic real"))
        assertEquals(line + "\r\n", RelayHead.swap(head, "Basic pass", null))
    }

    @Test
    fun aRequestWithoutThePassIsRefused() {
        assertNull(RelayHead.swap(line + "\r\n", "Basic pass", null))
        assertNull(RelayHead.swap(line + "Proxy-Authorization: Basic other\r\n\r\n", "Basic pass", null))
    }

    @Test
    fun theRelayClosesAStranger() {
        val relay = TlsRelay("127.0.0.1", 9, "Basic pass", null)
        Socket().use { socket ->
            socket.connect(relay.address, 2000)
            socket.soTimeout = 2000
            socket.getOutputStream().write((line + "\r\n").toByteArray())
            assertEquals(-1, socket.getInputStream().read())
        }
        relay.close()
    }
}
