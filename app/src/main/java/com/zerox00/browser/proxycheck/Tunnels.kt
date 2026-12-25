package com.zerox00.browser.proxycheck

import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

internal object Tunnels {
    fun open(kind: ProxyKind, entry: ProxyEntry, target: Target, link: Link, timing: Timing): Tunnel {
        val raw = connect(entry, link)
        timing.connected()
        try {
            val base: Socket = if (kind == ProxyKind.HTTPS) secure(raw, entry.host, link) else raw
            when (kind) {
                ProxyKind.HTTP, ProxyKind.HTTPS -> httpConnect(base, entry, target, link)
                ProxyKind.SOCKS5 -> socks5(base, entry, target, link)
                ProxyKind.SOCKS4 -> socks4(base, entry, target, link)
                ProxyKind.SOCKS -> throw ProxyFailure(Failure.PROTOCOL)
            }
            return Tunnel(base, raw)
        } catch (e: IOException) {
            link.guard.release(raw)
            throw e
        }
    }

    fun wrap(socket: Socket, host: String, link: Link): SSLSocket {
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        val ssl = factory.createSocket(socket, host, socket.port, true) as SSLSocket
        link.deadline.arm(ssl)
        ssl.startHandshake()
        if (!HttpsURLConnection.getDefaultHostnameVerifier().verify(host, ssl.session)) throw ProxyFailure(Failure.TLS)
        return ssl
    }

    private fun secure(raw: Socket, host: String, link: Link): Socket = wrap(raw, host, link)

    private fun connect(entry: ProxyEntry, link: Link): Socket {
        val addresses = link.resolver.lookup(entry.host, link.deadline)
        var last: IOException = ProxyFailure(Failure.DNS)
        for (address in addresses.take(2)) {
            val socket = link.guard.track(Socket())
            try {
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(address, entry.port), link.deadline.check())
                return socket
            } catch (e: IOException) {
                link.guard.release(socket)
                last = e
            }
        }
        throw last
    }

    private fun httpConnect(socket: Socket, entry: ProxyEntry, target: Target, link: Link) {
        val hostPort = "${target.host}:${target.port}"
        val request = StringBuilder()
        request.append("CONNECT ").append(hostPort).append(" HTTP/1.1\r\n")
        request.append("Host: ").append(hostPort).append("\r\n")
        if (entry.user.isNotEmpty()) request.append("Proxy-Authorization: Basic ").append(basic(entry)).append("\r\n")
        request.append("Proxy-Connection: Keep-Alive\r\nUser-Agent: ").append(Wire.AGENT).append("\r\n\r\n")
        Wire.write(socket, request.toString().toByteArray(Charsets.ISO_8859_1), link.deadline)
        val code = Wire.statusOf(Wire.readHead(socket, link.deadline)) ?: throw ProxyFailure(Failure.PROTOCOL)
        when {
            code in 200..299 -> return
            code == 407 -> throw ProxyFailure(Failure.AUTH)
            else -> throw ProxyFailure(Failure.DENIED)
        }
    }

    private fun basic(entry: ProxyEntry): String {
        val raw = "${entry.user}:${entry.pass}".toByteArray(Charsets.UTF_8)
        return Base64.encodeToString(raw, Base64.NO_WRAP)
    }

    private fun socks5(socket: Socket, entry: ProxyEntry, target: Target, link: Link) {
        val deadline = link.deadline
        val login = entry.user.isNotEmpty()
        Wire.write(socket, if (login) byteArrayOf(5, 2, 0, 2) else byteArrayOf(5, 1, 0), deadline)
        val pick = Wire.readExact(socket, 2, deadline)
        if (pick[0].toInt() != 5) throw ProxyFailure(Failure.PROTOCOL)
        when (pick[1].toInt() and 0xFF) {
            0 -> Unit
            2 -> if (login) socks5Login(socket, entry, deadline) else throw ProxyFailure(Failure.AUTH)
            else -> throw ProxyFailure(Failure.AUTH)
        }
        val host = target.host.toByteArray(Charsets.US_ASCII)
        val request = ByteArrayOutputStream()
        request.write(byteArrayOf(5, 1, 0, 3, host.size.toByte()))
        request.write(host)
        request.write(target.port shr 8)
        request.write(target.port and 0xFF)
        Wire.write(socket, request.toByteArray(), deadline)
        socks5Reply(socket, deadline)
    }

    private fun socks5Login(socket: Socket, entry: ProxyEntry, deadline: Deadline) {
        val user = entry.user.toByteArray(Charsets.UTF_8)
        val pass = entry.pass.toByteArray(Charsets.UTF_8)
        if (user.size > 255 || pass.size > 255) throw ProxyFailure(Failure.AUTH)
        val packet = ByteArrayOutputStream()
        packet.write(1)
        packet.write(user.size)
        packet.write(user)
        packet.write(pass.size)
        packet.write(pass)
        Wire.write(socket, packet.toByteArray(), deadline)
        val reply = Wire.readExact(socket, 2, deadline)
        if (reply[1].toInt() != 0) throw ProxyFailure(Failure.AUTH)
    }

    private fun socks5Reply(socket: Socket, deadline: Deadline) {
        val head = Wire.readExact(socket, 4, deadline)
        if (head[0].toInt() != 5) throw ProxyFailure(Failure.PROTOCOL)
        if (head[1].toInt() != 0) throw ProxyFailure(Failure.DENIED)
        val rest = when (head[3].toInt() and 0xFF) {
            1 -> 6
            4 -> 18
            3 -> (Wire.readExact(socket, 1, deadline)[0].toInt() and 0xFF) + 2
            else -> throw ProxyFailure(Failure.PROTOCOL)
        }
        Wire.readExact(socket, rest, deadline)
    }

    private fun socks4(socket: Socket, entry: ProxyEntry, target: Target, link: Link) {
        val addresses = link.resolver.lookup(target.host, link.deadline)
        val ip = addresses.filterIsInstance<Inet4Address>().firstOrNull() ?: throw ProxyFailure(Failure.DNS)
        val request = ByteArrayOutputStream()
        request.write(byteArrayOf(4, 1))
        request.write(target.port shr 8)
        request.write(target.port and 0xFF)
        request.write(ip.address)
        request.write(entry.user.toByteArray(Charsets.UTF_8))
        request.write(0)
        Wire.write(socket, request.toByteArray(), link.deadline)
        val reply = Wire.readExact(socket, 8, link.deadline)
        if (reply[0].toInt() != 0) throw ProxyFailure(Failure.PROTOCOL)
        when (reply[1].toInt() and 0xFF) {
            0x5A -> return
            0x5C, 0x5D -> throw ProxyFailure(Failure.AUTH)
            else -> throw ProxyFailure(Failure.DENIED)
        }
    }
}
