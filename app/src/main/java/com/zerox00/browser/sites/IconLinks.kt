package com.zerox00.browser.sites

import java.net.URI
import java.net.URISyntaxException

internal object IconLinks {
    private val TAG = Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val ATTR = Regex("([a-zA-Z-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')")
    private val OWN = listOf("/favicon.svg", "/apple-touch-icon.png", "/favicon.ico")

    fun parse(html: String, page: String): List<String> {
        val base = try {
            URI(page)
        } catch (e: URISyntaxException) {
            return emptyList()
        }
        val declared = TAG.findAll(html).mapNotNull { read(it.value, IconSources.base(html, base)) }.sortedByDescending { it.second }.map { it.first }
        val own = OWN.mapNotNull { resolve(base, it) }
        return (declared + own).distinct().toList()
    }

    private fun read(tag: String, base: URI): Pair<String, Int>? {
        val attrs = ATTR.findAll(tag).associate { it.groupValues[1].lowercase() to (it.groupValues[2] + it.groupValues[3]) }
        val rel = attrs["rel"].orEmpty().lowercase().split(' ').filter { it.isNotEmpty() }
        if (rel.none { it == "icon" || it == "apple-touch-icon" || it == "apple-touch-icon-precomposed" }) return null
        val href = attrs["href"]?.replace("&amp;", "&")?.trim().orEmpty()
        val url = resolve(base, href) ?: return null
        return url to score(url, attrs, rel)
    }

    private fun score(url: String, attrs: Map<String, String>, rel: List<String>): Int {
        val path = url.substringBefore('?').lowercase()
        if (attrs["type"] == "image/svg+xml" || path.endsWith(".svg")) return 10000
        IconRank.declared(attrs["sizes"].orEmpty()).takeIf { it > 0 }?.let { return it }
        return if (rel.any { it.startsWith("apple-touch") }) 180 else 16
    }

    private fun resolve(base: URI, href: String): String? {
        if (href.isEmpty()) return null
        if (href.startsWith("data:image/")) return href
        val target = try {
            base.resolve(href)
        } catch (e: IllegalArgumentException) {
            return null
        }
        return target.toString().takeIf { target.scheme == "https" && !target.host.isNullOrEmpty() }
    }
}
