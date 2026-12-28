package com.zerox00.browser.web

import java.util.Locale

internal data class ParsedCookie(
    val name: String,
    val value: String,
    val domain: String,
    val hostOnly: Boolean,
    val path: String,
    val secure: Boolean,
    val httpOnly: Boolean,
    val maxAge: Long,
) {
    fun url(): String = "https://$domain/"

    fun header(): String = buildString {
        append(name).append('=').append(value)
        append("; Path=").append(path)
        if (!hostOnly) append("; Domain=").append(domain)
        append("; Max-Age=").append(maxAge)
        if (secure) append("; Secure")
        if (httpOnly) append("; HttpOnly")
    }
}

internal object CookieParse {
    private const val MAX_TEXT = 400_000
    private const val MAX_COOKIES = 300
    private const val MAX_PAIR = 4096
    private const val FIELDS = 7
    private const val MILLIS_FROM = 100_000_000_000L
    private const val SESSION_SECONDS = 30L * 24 * 3600
    private const val HTTP_ONLY = "#HttpOnly_"
    private val PATH = Regex("^/[A-Za-z0-9._~%+@:,=!\$&'()*/-]*\$")
    private val DOMAIN = Regex("^[a-z0-9]([a-z0-9.-]*[a-z0-9])?\$")
    private val HEADER = Regex("^cookie:\\s*", RegexOption.IGNORE_CASE)
    private val ATTRIBUTES = setOf("path", "domain", "expires", "max-age", "secure", "httponly", "samesite")

    fun parse(text: String, siteHost: String, nowSeconds: Long): List<ParsedCookie> {
        val host = siteHost.lowercase(Locale.ROOT)
        if (host.isEmpty()) return emptyList()
        val base = SiteFamily.baseOf(host)
        val found = LinkedHashMap<String, ParsedCookie>()
        for (raw in text.take(MAX_TEXT).lineSequence()) {
            if (found.size >= MAX_COOKIES) break
            lineCookies(raw.trim(' ', '\r'), host, base, nowSeconds).forEach {
                found[it.domain + "|" + it.path + "|" + it.name] = it
            }
        }
        return found.values.toList()
    }

    private fun lineCookies(line: String, host: String, base: String, now: Long): List<ParsedCookie> {
        if (line.isEmpty()) return emptyList()
        val flagged = line.startsWith(HTTP_ONLY)
        if (line.startsWith("#") && !flagged) return emptyList()
        val fields = line.removePrefix(HTTP_ONLY).split('\t')
        if (fields.size == FIELDS) return listOfNotNull(netscape(fields, flagged, base, now))
        return pairs(line.replaceFirst(HEADER, ""), host, now)
    }

    private fun netscape(f: List<String>, httpOnly: Boolean, base: String, now: Long): ParsedCookie? {
        val raw = f[0].trim().lowercase(Locale.ROOT)
        val domain = raw.removePrefix(".")
        if (!DOMAIN.matches(domain) || !inScope(domain, base)) return null
        val subdomains = flag(f[1]) ?: return null
        val secure = flag(f[3]) ?: return null
        val stamp = f[4].trim().toLongOrNull() ?: return null
        val expires = if (stamp > MILLIS_FROM) stamp / 1000 else stamp
        if (expires in 1..now) return null
        val maxAge = if (expires > 0) expires - now else SESSION_SECONDS
        val domainWide = subdomains || raw.startsWith(".")
        return build(f[5].trim(), f[6].trim(), domain, !domainWide, f[2].trim(), secure, httpOnly, maxAge)
    }

    private fun pairs(body: String, host: String, now: Long): List<ParsedCookie> = body.split(';').mapNotNull { piece ->
        val cut = piece.indexOf('=')
        val name = if (cut > 0) piece.substring(0, cut).trim() else ""
        if (name.isEmpty() || name.lowercase(Locale.ROOT) in ATTRIBUTES) return@mapNotNull null
        build(name, piece.substring(cut + 1).trim(), host, true, "/", false, false, SESSION_SECONDS)
    }

    private fun build(
        name: String,
        value: String,
        domain: String,
        hostOnly: Boolean,
        path: String,
        secure: Boolean,
        httpOnly: Boolean,
        maxAge: Long,
    ): ParsedCookie? {
        if (!validName(name) || !validValue(value) || name.length + value.length > MAX_PAIR) return null
        if (!PATH.matches(path)) return null
        if (name.startsWith("__Host-") && (!hostOnly || path != "/")) return null
        val mustBeSecure = name.startsWith("__Host-") || name.startsWith("__Secure-")
        return ParsedCookie(name, value, domain, hostOnly, path, secure || mustBeSecure, httpOnly, maxAge)
    }

    private fun inScope(domain: String, base: String): Boolean = domain == base || domain.endsWith(".$base")

    private fun flag(text: String): Boolean? = when (text.trim().uppercase(Locale.ROOT)) {
        "TRUE" -> true
        "FALSE" -> false
        else -> null
    }

    private fun validName(name: String): Boolean =
        name.isNotEmpty() && name.none { it.code <= 0x20 || it.code == 0x7f || it == ';' || it == '=' }

    private fun validValue(value: String): Boolean =
        value.none { it.code < 0x20 || it.code == 0x7f || it == ';' }
}
