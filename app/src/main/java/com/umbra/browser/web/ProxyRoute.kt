package com.umbra.browser.web

import android.util.Base64
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL

internal object ProxyRoute {
    private class Route(val proxy: Proxy, val header: String?)

    @Volatile private var wanted = false
    @Volatile private var route: Route? = null

    fun expect(on: Boolean) {
        wanted = on
        if (!on) route = null
    }

    fun use(parts: ProxyParts, login: Pair<String, String>?) {
        val address = InetSocketAddress.createUnresolved(parts.host, parts.port)
        val proxy = Proxy(if (parts.socks) Proxy.Type.SOCKS else Proxy.Type.HTTP, address)
        route = Route(proxy, if (parts.socks) null else login?.let { basic(it) })
    }

    fun wanted(): Boolean = wanted

    fun blocking(): Boolean = (wanted && route == null) || (route == null && VpnGuard.blocks())

    fun active(): Boolean = wanted && route != null

    fun open(url: URL): HttpURLConnection {
        if (VpnGuard.blocks() && route == null) throw IOException("vpn is off")
        if (!wanted) return url.openConnection() as HttpURLConnection
        val current = route ?: throw IOException("proxy is not active")
        val connection = url.openConnection(current.proxy) as HttpURLConnection
        current.header?.let { connection.setRequestProperty("Proxy-Authorization", it) }
        return connection
    }

    private fun basic(login: Pair<String, String>): String =
        "Basic " + Base64.encodeToString("${login.first}:${login.second}".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
}
