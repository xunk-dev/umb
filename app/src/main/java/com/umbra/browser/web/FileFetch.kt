package com.umbra.browser.web

import android.webkit.CookieManager
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

internal object FileFetch {
    private const val HOPS = 5
    private const val TIMEOUT_MS = 15000

    fun decodable(dataUrl: String): String? {
        if (!dataUrl.startsWith("data:")) return null
        val comma = dataUrl.indexOf(',')
        if (comma < 0 || !dataUrl.substring(0, comma).endsWith(";base64")) return null
        return dataUrl.substring(comma + 1)
    }

    fun copy(url: String, agent: String?, output: OutputStream, cookies: CookieManager = CookieManager.getInstance()) {
        var current = URL(url)
        repeat(HOPS) {
            val connection = open(current, agent, cookies)
            try {
                val code = connection.responseCode
                if (code == HttpURLConnection.HTTP_OK) {
                    connection.inputStream.use { it.copyTo(output) }
                    return
                }
                val next = connection.getHeaderField("Location")
                if (code !in 300..399 || next == null) throw IOException("HTTP $code")
                current = URL(current, next)
            } finally {
                connection.disconnect()
            }
        }
        throw IOException("redirects")
    }

    private fun open(url: URL, agent: String?, cookies: CookieManager): HttpURLConnection {
        if (url.protocol != "https") throw IOException("insecure")
        val connection = ProxyRoute.open(url)
        connection.instanceFollowRedirects = false
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        agent?.let { connection.setRequestProperty("User-Agent", it) }
        cookies.getCookie(url.toString())?.let { connection.setRequestProperty("Cookie", it) }
        return connection
    }
}
