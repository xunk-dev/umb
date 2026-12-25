package com.zerox00.browser.sites

import java.net.URI
import java.net.URISyntaxException

internal object PageName {
    private const val MAX = 30
    private val META = Regex("<meta\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val LINK = Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val TITLE = Regex("<title\\b[^>]*>([^<]*)</title>", RegexOption.IGNORE_CASE)
    private val ATTR = Regex("([a-zA-Z:-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')")
    private val ENTITY = Regex("&(#x[0-9a-fA-F]+|#[0-9]+|amp|quot|apos|lt|gt|nbsp);")
    private val SPLIT = Regex("\\s+[|\\-–—·•]\\s+|\\s*[|•·]\\s*")
    private val KEYS = listOf("og:site_name", "application-name", "apple-mobile-web-app-title")
    private val JUNK = listOf("just a moment", "log in", "login", "sign in", "signin", "attention required", "redirect", "error", "403", "404", "تسجيل الدخول", "لحظة")
    private val PREFIXES = setOf("www", "web", "app", "m", "mobile", "chat")

    fun parse(html: String, url: String): String = declared(html) ?: titled(html, url) ?: host(url)

    fun declared(html: String): String? {
        val metas = META.findAll(html).map { tag ->
            ATTR.findAll(tag.value).associate { it.groupValues[1].lowercase() to (it.groupValues[2] + it.groupValues[3]) }
        }.toList()
        return KEYS.firstNotNullOfOrNull { key ->
            metas.firstOrNull { (it["property"] ?: it["name"])?.lowercase() == key }?.get("content")?.let(::clean)
        }
    }

    fun manifestLink(html: String, url: String): String? {
        val href = LINK.findAll(html).map { tag ->
            ATTR.findAll(tag.value).associate { it.groupValues[1].lowercase() to (it.groupValues[2] + it.groupValues[3]) }
        }.firstOrNull { it["rel"]?.lowercase() == "manifest" }?.get("href") ?: return null
        val target = try {
            URI(url).resolve(decode(href).trim())
        } catch (e: IllegalArgumentException) {
            return null
        }
        return target.toString().takeIf { target.scheme == "https" }
    }

    fun bareHost(url: String): String? = try {
        URI(url).host?.lowercase()?.removePrefix("www.")
    } catch (e: URISyntaxException) {
        null
    }

    fun host(url: String): String {
        val host = try {
            URI(url).host
        } catch (e: URISyntaxException) {
            null
        }.orEmpty()
        val parts = host.split('.').filter { it.isNotEmpty() }
        val trimmed = if (parts.size > 2 && parts.first() in PREFIXES) parts.drop(1) else parts
        return trimmed.firstOrNull().orEmpty().replaceFirstChar { it.uppercase() }.take(MAX)
    }

    fun titled(html: String, url: String): String? {
        val title = TITLE.find(html)?.groupValues?.get(1) ?: return null
        return fromTitle(title, url)
    }

    fun fromTitle(title: String, url: String): String? {
        val parts = decode(title).split(SPLIT).mapNotNull(::clean)
        val key = host(url)
        return parts.firstOrNull { it.contains(key, ignoreCase = true) } ?: parts.minByOrNull { it.length }
    }

    fun clean(raw: String): String? {
        val text = decode(raw).replace(Regex("\\s+"), " ").trim()
        if (text.isEmpty() || JUNK.any { text.lowercase().startsWith(it) }) return null
        return text.take(MAX).trim()
    }

    private fun decode(text: String): String = ENTITY.replace(text) { match ->
        when (val code = match.groupValues[1]) {
            "amp" -> "&"
            "quot" -> "\""
            "apos" -> "'"
            "lt" -> "<"
            "gt" -> ">"
            "nbsp" -> " "
            else -> {
                val point = if (code.startsWith("#x")) code.drop(2).toIntOrNull(16) else code.drop(1).toIntOrNull()
                if (point != null && Character.isValidCodePoint(point)) String(Character.toChars(point)) else match.value
            }
        }
    }
}
