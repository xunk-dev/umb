package com.zerox00.browser.web

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import androidx.webkit.ServiceWorkerClientCompat
import androidx.webkit.ServiceWorkerControllerCompat
import androidx.webkit.WebViewFeature
import com.zerox00.browser.ghost.GhostProfile
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import java.util.concurrent.ConcurrentHashMap

internal object GhostWorkers {
    private val MARK = Regex("[?&]__mxw=([a-z0-9])$")
    private val CHARSET = Regex("charset=\"?([^;\"]+)", RegexOption.IGNORE_CASE)
    private val SKIP = setOf("cookie", "user-agent", "accept-language", "accept-encoding", "host", "connection", "content-length")
    private val DROP = setOf("content-length", "content-encoding", "transfer-encoding", "connection", "keep-alive", "set-cookie", "content-type")
    private const val MAX_BYTES = 8 * 1024 * 1024
    private val sites = ConcurrentHashMap<String, Entry>()
    @Volatile private var serviceClient = false

    class Entry(val bases: Set<String>, val prefix: String, val agent: String, val language: String?, val cookies: CookieManager)

    fun register(context: Context, key: String, bases: Set<String>, profile: GhostProfile, agent: String, cookies: CookieManager) {
        installServiceClient()
        val head = profile.script()
        if (head.isEmpty()) {
            sites.remove(key)
            return
        }
        sites[key] = Entry(bases, ascii(head + HookScript.ghost(context)), agent, profile.acceptLanguage(), cookies)
    }

    fun intercept(request: WebResourceRequest): WebResourceResponse? {
        val url = request.url.toString()
        val kind = MARK.find(url)?.groupValues?.get(1) ?: return null
        if (request.isForMainFrame || !request.method.equals("GET", true)) return null
        val host = request.url.host.orEmpty()
        val entry = sites.values.firstOrNull { SiteFamily.allows(it.bases, host) } ?: return null
        val from = request.requestHeaders.entries.firstOrNull { it.key.equals("Referer", true) || it.key.equals("Origin", true) }
        if (!SiteFamily.trusts(entry.bases, from?.value)) return null
        val plain = url.replace(MARK, "")
        return when (kind) {
            "s" -> response("text/javascript", "utf-8", 200, "OK", emptyMap(), entry.prefix.toByteArray(Charsets.US_ASCII))
            "m" -> fetch(plain, request.requestHeaders, entry, "import ${AdapterScript.quote(shimUrl(plain))};\n")
            else -> fetch(plain, request.requestHeaders, entry, entry.prefix)
        }
    }

    private fun shimUrl(plain: String): String = plain + (if (plain.contains('?')) "&" else "?") + "__mxw=s"

    private fun fetch(url: String, headers: Map<String, String>, entry: Entry, prefix: String): WebResourceResponse? {
        val conn = try {
            ProxyRoute.open(URL(url))
        } catch (e: IOException) {
            return null
        }
        return try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.instanceFollowRedirects = false
            headers.forEach { (name, value) -> if (name.lowercase() !in SKIP) conn.setRequestProperty(name, value) }
            conn.setRequestProperty("User-Agent", entry.agent)
            entry.language?.let { conn.setRequestProperty("Accept-Language", it) }
            entry.cookies.getCookie(url)?.let { conn.setRequestProperty("Cookie", it) }
            answer(conn, url, prefix, entry.cookies)
        } catch (e: IOException) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun answer(conn: HttpURLConnection, url: String, prefix: String, cookies: CookieManager): WebResourceResponse? {
        val code = conn.responseCode
        val fields = conn.headerFields.filterKeys { it != null }
        fields.entries.filter { it.key.equals("Set-Cookie", true) }.flatMap { it.value }
            .forEach { cookies.setCookie(url, it) }
        if (code !in 200..299) return null
        val body = conn.inputStream.use { read(it) } ?: return null
        val type = conn.contentType.orEmpty()
        val mime = type.substringBefore(';').trim().ifEmpty { "text/javascript" }
        val charset = CHARSET.find(type)?.groupValues?.get(1)?.trim() ?: "utf-8"
        val encoding = try {
            Charset.forName(charset)
        } catch (e: IllegalArgumentException) {
            Charsets.UTF_8
        }
        val out = headersOf(fields)
        val reason = conn.responseMessage?.takeIf { it.isNotBlank() } ?: "OK"
        return response(mime, charset, code, reason, out, prefix.toByteArray(encoding) + body)
    }

    private fun headersOf(fields: Map<String, List<String>>): Map<String, String> =
        fields.filterKeys { it.lowercase() !in DROP }.mapValues { it.value.joinToString(", ") }

    private fun response(mime: String, charset: String, code: Int, reason: String, headers: Map<String, String>, bytes: ByteArray) =
        WebResourceResponse(mime, charset, code, reason, headers, ByteArrayInputStream(bytes))

    private fun read(input: InputStream): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) return out.toByteArray()
            if (out.size() + n > MAX_BYTES) return null
            out.write(buffer, 0, n)
        }
    }

    private fun ascii(text: String): String = buildString {
        text.forEach { c -> if (c.code < 0x80) append(c) else append("\\u").append(c.code.toString(16).padStart(4, '0')) }
    }

    private fun installServiceClient() {
        if (serviceClient) return
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.SERVICE_WORKER_BASIC_USAGE)) return
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.SERVICE_WORKER_SHOULD_INTERCEPT_REQUEST)) return
        serviceClient = true
        ServiceWorkerControllerCompat.getInstance().setServiceWorkerClient(object : ServiceWorkerClientCompat() {
            override fun shouldInterceptRequest(request: WebResourceRequest): WebResourceResponse? =
                if (ProxyRoute.blocking()) response("text/plain", "utf-8", 503, "Service Unavailable", emptyMap(), ByteArray(0))
                else intercept(request)
        })
    }
}
