package com.zerox00.browser.proxycheck

import java.io.DataInputStream
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyCheckerTest {
    private val servers = ArrayList<ServerSocket>()
    private val guard = CheckGuard()
    private val resolver = Resolver()
    private val plain = listOf(Target("example.test", 80, "/generate_204", tls = false))

    @After
    fun tearDown() {
        servers.forEach { it.close() }
        resolver.close()
    }

    private fun env(timeoutMs: Int = 4000) = CheckEnv(CheckSettings(timeoutMs, 1, 1), guard, resolver, plain)

    private fun serve(handler: (Socket) -> Unit): Int {
        val server = ServerSocket(0, 20, InetAddress.getByName("127.0.0.1"))
        servers.add(server)
        val thread = Thread {
            while (!server.isClosed) {
                val client = try {
                    server.accept()
                } catch (e: IOException) {
                    break
                }
                client.soTimeout = 3000
                Thread {
                    try {
                        handler(client)
                    } catch (e: IOException) {
                        return@Thread
                    } finally {
                        client.close()
                    }
                }.start()
            }
        }
        thread.isDaemon = true
        thread.start()
        return server.localPort
    }

    private fun readHead(client: Socket): String? {
        val input = client.getInputStream()
        val seen = StringBuilder()
        while (!seen.endsWith("\r\n\r\n")) {
            val next = input.read()
            if (next < 0) return null
            seen.append(next.toChar())
        }
        return seen.toString()
    }

    private fun drain(client: Socket) {
        val input = client.getInputStream()
        while (input.read() >= 0) continue
    }

    private fun answerTarget(client: Socket) {
        if (readHead(client) == null) return
        client.getOutputStream().write("HTTP/1.1 204 No Content\r\n\r\n".toByteArray())
    }

    private fun socks5(client: Socket, login: Boolean) {
        val input = DataInputStream(client.getInputStream())
        val out = client.getOutputStream()
        if (input.readByte().toInt() != 5) return
        input.readFully(ByteArray(input.readUnsignedByte()))
        if (login) {
            out.write(byteArrayOf(5, 2))
            input.readByte()
            input.readFully(ByteArray(input.readUnsignedByte()))
            input.readFully(ByteArray(input.readUnsignedByte()))
            out.write(byteArrayOf(1, 0))
        } else {
            out.write(byteArrayOf(5, 0))
        }
        input.readFully(ByteArray(4))
        input.readFully(ByteArray(input.readUnsignedByte() + 2))
        out.write(byteArrayOf(5, 0, 0, 1, 0, 0, 0, 0, 0, 0))
        answerTarget(client)
    }

    private fun httpProxy(client: Socket, status: String) {
        val head = readHead(client) ?: return
        if (!head.startsWith("CONNECT ")) return
        client.getOutputStream().write("HTTP/1.1 $status\r\n\r\n".toByteArray())
        if (status.startsWith("200")) answerTarget(client)
    }

    @Test
    fun socks5WithoutLoginWorks() {
        val port = serve { socks5(it, false) }
        val outcome = ProxyChecker.check(ProxyEntry(ProxyKind.SOCKS5, "127.0.0.1", port), env())
        assertTrue(outcome.ok)
        assertEquals(ProxyKind.SOCKS5, outcome.entry.kind)
        assertTrue(outcome.totalMs >= outcome.tunnelMs)
    }

    @Test
    fun socks5WithLoginWorks() {
        val port = serve { socks5(it, true) }
        val outcome = ProxyChecker.check(ProxyEntry(ProxyKind.SOCKS5, "127.0.0.1", port, "user", "pass"), env())
        assertTrue(outcome.ok)
    }

    @Test
    fun httpConnectWorks() {
        val port = serve { httpProxy(it, "200 Connection established") }
        val outcome = ProxyChecker.check(ProxyEntry(ProxyKind.HTTP, "127.0.0.1", port), env())
        assertTrue(outcome.ok)
    }

    @Test
    fun unknownTypeIsDetected() {
        val port = serve { socks5(it, false) }
        val outcome = ProxyChecker.check(ProxyEntry(null, "127.0.0.1", port), env())
        assertTrue(outcome.ok)
        assertEquals(ProxyKind.SOCKS5, outcome.entry.kind)
    }

    @Test
    fun closedPortIsRefused() {
        val free = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val port = free.localPort
        free.close()
        val outcome = ProxyChecker.check(ProxyEntry(ProxyKind.SOCKS5, "127.0.0.1", port), env())
        assertFalse(outcome.ok)
        assertEquals(Failure.REFUSED, outcome.failure)
    }

    @Test
    fun silentServerTimesOut() {
        val port = serve { drain(it) }
        val outcome = ProxyChecker.check(ProxyEntry(ProxyKind.HTTP, "127.0.0.1", port), env(600))
        assertEquals(Failure.TIMEOUT, outcome.failure)
    }

    @Test
    fun refusedTunnelIsDenied() {
        val port = serve { httpProxy(it, "403 Forbidden") }
        val outcome = ProxyChecker.check(ProxyEntry(ProxyKind.HTTP, "127.0.0.1", port), env())
        assertEquals(Failure.DENIED, outcome.failure)
    }

    @Test
    fun loginRequiredIsReported() {
        val port = serve { httpProxy(it, "407 Proxy Authentication Required") }
        val outcome = ProxyChecker.check(ProxyEntry(ProxyKind.HTTP, "127.0.0.1", port), env())
        assertEquals(Failure.AUTH, outcome.failure)
    }
}
