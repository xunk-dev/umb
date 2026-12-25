package com.zerox00.browser

import com.zerox00.browser.web.ProxyUrl

data class ProxyFields(val scheme: String = DEFAULT, val host: String = "", val port: String = "") {
    fun url(): String {
        val name = host.trim()
        if (name.isEmpty() && port.isEmpty()) return ""
        if (name.contains("://")) return name
        val shown = if (name.contains(':') && !name.startsWith("[")) "[$name]" else name
        return "$scheme://$shown:$port"
    }

    fun withHost(text: String): ProxyFields {
        val parts = if (text.contains("://")) ProxyUrl.split(text) else null
        return if (parts == null) copy(host = text.take(MAX_HOST)) else ProxyFields(parts.scheme, parts.host, parts.port.toString())
    }

    companion object {
        const val DEFAULT = "http"
        const val MAX_HOST = 150
        val SCHEMES = listOf("http", "https", "socks", "socks5")

        fun of(url: String): ProxyFields {
            val clean = url.trim()
            if (clean.isEmpty()) return ProxyFields()
            val parts = ProxyUrl.split(clean) ?: return ProxyFields(host = clean.take(MAX_HOST))
            return ProxyFields(parts.scheme, parts.host, parts.port.toString())
        }
    }
}
