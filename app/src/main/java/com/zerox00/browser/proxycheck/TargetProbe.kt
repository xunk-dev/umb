package com.zerox00.browser.proxycheck

import java.net.Socket

internal object TargetProbe {
    fun fetch(tunnel: Socket, target: Target, link: Link) {
        val stream: Socket = if (target.tls) Tunnels.wrap(tunnel, target.host, link) else tunnel
        val request = "GET ${target.path} HTTP/1.1\r\nHost: ${target.host}\r\nUser-Agent: ${Wire.AGENT}\r\n" +
            "Accept: */*\r\nConnection: close\r\n\r\n"
        Wire.write(stream, request.toByteArray(Charsets.ISO_8859_1), link.deadline)
        val code = Wire.statusOf(Wire.readHead(stream, link.deadline)) ?: throw ProxyFailure(Failure.BAD_REPLY)
        if (code != target.expect) throw ProxyFailure(Failure.BAD_REPLY)
    }
}
