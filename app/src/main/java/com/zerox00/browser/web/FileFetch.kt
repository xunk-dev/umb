package com.zerox00.browser.web

import android.webkit.CookieManager
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

internal class Fetched(val disposition: String?, val type: String?, val url: String)

internal class Post(val type: String, val body: File, val origin: String)

internal object FileFetch {
    private const val HOPS = 10
    private const val TIMEOUT_MS = 30000
    private const val RETRIES = 3
    private const val CHUNK = 65536
    private const val PAUSE_MS = 1000L
    private const val TEMPORARY = 307
    private const val PERMANENT = 308

    fun decodable(dataUrl: String): String? {
        if (!dataUrl.startsWith("data:")) return null
        val comma = dataUrl.indexOf(',')
        if (comma < 0 || !dataUrl.substring(0, comma).endsWith(";base64")) return null
        return dataUrl.substring(comma + 1)
    }

    fun origin(page: String?): String? {
        val url = page?.let { runCatching { URL(it) }.getOrNull() } ?: return null
        if (url.protocol != "https") return null
        val port = if (url.port < 0) "" else ":${url.port}"
        return "https://${url.host}$port/"
    }

    fun copy(
        url: String,
        agent: String?,
        output: OutputStream,
        cookies: CookieManager = CookieManager.getInstance(),
        referer: String? = null,
        post: Post? = null,
    ): Fetched {
        var current = URL(url)
        var form = post
        repeat(HOPS) {
            val connection = open(current, agent, cookies, referer)
            try {
                form?.let { send(connection, it) }
                val code = connection.responseCode
                remember(connection, current, cookies)
                if (code == HttpURLConnection.HTTP_OK || code == HttpURLConnection.HTTP_NOT_AUTHORITATIVE) {
                    val meta = Fetched(connection.getHeaderField("Content-Disposition"), connection.contentType, current.toString())
                    val target = current
                    val again = if (form == null) ({ open(target, agent, cookies, referer) }) else null
                    receive(connection, output, again)
                    return meta
                }
                val next = connection.getHeaderField("Location")
                if (code !in 300..399 || next == null) throw IOException("HTTP $code")
                current = URL(current, next)
                if (code != TEMPORARY && code != PERMANENT) form = null
            } finally {
                connection.disconnect()
            }
        }
        throw IOException("redirects")
    }

    private fun receive(first: HttpURLConnection, output: OutputStream, reopen: (() -> HttpURLConnection)?) {
        val packed = first.getHeaderField("Content-Encoding").equals("gzip", ignoreCase = true)
        val total = if (packed) -1L else first.getHeaderField("Content-Length")?.toLongOrNull() ?: -1L
        val validator = validator(first)
        var done = pump(first, output, 0L, total, packed)
        var tries = 0
        while (done < total) {
            if (reopen == null || validator == null || tries++ >= RETRIES) throw IOException("truncated")
            val next = resume(reopen, done, validator)
            if (next == null) {
                Thread.sleep(PAUSE_MS * tries)
                continue
            }
            try {
                done = pump(next, output, done, total, false)
            } finally {
                next.disconnect()
            }
        }
    }

    private fun resume(reopen: () -> HttpURLConnection, from: Long, validator: String): HttpURLConnection? {
        val next = reopen()
        next.setRequestProperty("Range", "bytes=$from-")
        next.setRequestProperty("If-Range", validator)
        val code = try {
            next.responseCode
        } catch (e: IOException) {
            next.disconnect()
            return null
        }
        val range = next.getHeaderField("Content-Range")
        if (code == HttpURLConnection.HTTP_PARTIAL && range?.startsWith("bytes $from-") == true) return next
        next.disconnect()
        throw IOException("resume")
    }

    private fun send(connection: HttpURLConnection, post: Post) {
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setFixedLengthStreamingMode(post.body.length())
        connection.setRequestProperty("Content-Type", post.type)
        connection.setRequestProperty("Origin", post.origin.removeSuffix("/"))
        connection.outputStream.use { out -> post.body.inputStream().use { it.copyTo(out) } }
    }

    private fun validator(connection: HttpURLConnection): String? {
        if (!connection.getHeaderField("Accept-Ranges").equals("bytes", ignoreCase = true)) return null
        val tag = connection.getHeaderField("ETag")?.takeUnless { it.startsWith("W/") }
        return tag ?: connection.getHeaderField("Last-Modified")
    }

    private fun pump(connection: HttpURLConnection, output: OutputStream, from: Long, total: Long, packed: Boolean): Long {
        var count = from
        val raw = connection.inputStream
        val input = if (packed) GZIPInputStream(raw) else raw
        val buffer = ByteArray(CHUNK)
        try {
            while (true) {
                val read = try {
                    input.read(buffer)
                } catch (e: IOException) {
                    if (total < 0) throw e
                    -1
                }
                if (read < 0) return count
                output.write(buffer, 0, read)
                count += read
            }
        } finally {
            runCatching { input.close() }
        }
    }

    private fun remember(connection: HttpURLConnection, url: URL, cookies: CookieManager) {
        connection.headerFields
            .filterKeys { it.equals("Set-Cookie", ignoreCase = true) }
            .values.flatten()
            .forEach { cookies.setCookie(url.toString(), it) }
    }

    private fun open(url: URL, agent: String?, cookies: CookieManager, referer: String?): HttpURLConnection {
        if (url.protocol != "https") throw IOException("insecure")
        val connection = ProxyRoute.open(url)
        connection.instanceFollowRedirects = false
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.useCaches = false
        connection.setRequestProperty("Accept-Encoding", "identity")
        connection.setRequestProperty("Cache-Control", "no-cache, no-store")
        connection.setRequestProperty("Pragma", "no-cache")
        agent?.let { connection.setRequestProperty("User-Agent", it) }
        referer?.let { connection.setRequestProperty("Referer", it) }
        cookies.getCookie(url.toString())?.let { connection.setRequestProperty("Cookie", it) }
        return connection
    }
}
