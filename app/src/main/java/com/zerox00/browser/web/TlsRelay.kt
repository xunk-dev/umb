package com.zerox00.browser.web

import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.concurrent.thread

internal class TlsRelay(
    private val host: String,
    private val port: Int,
    private val pass: String,
    private val login: String?,
    private val encrypted: Boolean = true,
) {
    private val server = ServerSocket(0, BACKLOG, InetAddress.getLoopbackAddress())
    val address = InetSocketAddress(server.inetAddress, server.localPort)

    init {
        thread(name = "tls-relay", isDaemon = true) { accept() }
    }

    fun close() {
        quietly { server.close() }
    }

    private fun accept() {
        while (!server.isClosed) {
            val local = try {
                server.accept()
            } catch (e: IOException) {
                return
            }
            thread(isDaemon = true) { serve(local) }
        }
    }

    private fun serve(local: Socket) {
        var remote: Socket? = null
        try {
            local.soTimeout = TIMEOUT_MS
            val head = RelayHead.read(local.getInputStream())?.let { RelayHead.swap(it, pass, login) }
            if (head == null) return quietly { local.close() }
            val raw = Socket()
            remote = raw
            val tls = secure(raw)
            remote = tls
            tls.getOutputStream().write(head.toByteArray(Charsets.ISO_8859_1))
            local.soTimeout = 0
            thread(isDaemon = true) { pipe(tls, local) }
            pipe(local, tls)
        } catch (e: IOException) {
            quietly { local.close() }
            quietly { remote?.close() }
        }
    }

    private fun secure(raw: Socket): Socket {
        raw.connect(InetSocketAddress(host, port), TIMEOUT_MS)
        if (!encrypted) return raw
        raw.soTimeout = TIMEOUT_MS
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        val tls = factory.createSocket(raw, host, port, true) as SSLSocket
        tls.sslParameters = tls.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
        tls.startHandshake()
        tls.soTimeout = 0
        return tls
    }

    private fun pipe(from: Socket, to: Socket) {
        try {
            from.getInputStream().copyTo(to.getOutputStream())
        } catch (e: IOException) {
            return
        } finally {
            quietly { from.close() }
            quietly { to.close() }
        }
    }

    private fun quietly(action: () -> Unit) {
        try {
            action()
        } catch (e: IOException) {
            return
        }
    }

    private companion object {
        const val BACKLOG = 16
        const val TIMEOUT_MS = 15000
    }
}
