package com.zerox00.browser.proxycheck

import java.io.ByteArrayOutputStream
import java.net.Socket

internal object Wire {
    private const val MAX_HEAD = 16 * 1024
    const val AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"

    fun write(socket: Socket, bytes: ByteArray, deadline: Deadline) {
        deadline.arm(socket)
        val out = socket.getOutputStream()
        out.write(bytes)
        out.flush()
    }

    fun readExact(socket: Socket, count: Int, deadline: Deadline): ByteArray {
        val out = ByteArray(count)
        val input = socket.getInputStream()
        var got = 0
        while (got < count) {
            deadline.arm(socket)
            val n = input.read(out, got, count - got)
            if (n < 0) throw ProxyFailure(Failure.PROTOCOL)
            got += n
        }
        return out
    }

    fun readHead(socket: Socket, deadline: Deadline): String {
        val input = socket.getInputStream()
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(2048)
        while (buffer.size() < MAX_HEAD) {
            deadline.arm(socket)
            val n = input.read(chunk)
            if (n < 0) throw ProxyFailure(Failure.PROTOCOL)
            buffer.write(chunk, 0, n)
            val text = buffer.toString(Charsets.ISO_8859_1.name())
            if (text.contains("\r\n\r\n") || text.contains("\n\n")) return text
        }
        throw ProxyFailure(Failure.PROTOCOL)
    }

    fun statusOf(head: String): Int? {
        val line = head.substringBefore('\n').trim()
        if (!line.startsWith("HTTP/")) return null
        return line.split(' ').getOrNull(1)?.toIntOrNull()
    }
}
