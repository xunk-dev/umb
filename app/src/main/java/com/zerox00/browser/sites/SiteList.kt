package com.zerox00.browser.sites

import java.net.URI
import java.net.URISyntaxException

object SiteList {
    fun upsert(list: List<Site>, site: Site): List<Site> {
        val at = list.indexOfFirst { it.id == site.id }
        if (at < 0) return list + site
        val result = list.toMutableList()
        result[at] = site
        return result
    }

    fun remove(list: List<Site>, id: String): List<Site> = list.filter { it.id != id }

    fun move(list: List<Site>, id: String, delta: Int): List<Site> {
        val from = list.indexOfFirst { it.id == id }
        val to = from + delta
        if (from < 0 || to < 0 || to >= list.size) return list
        val result = list.toMutableList()
        val item = result.removeAt(from)
        result.add(to, item)
        return result
    }

    fun reorder(list: List<Site>, ids: List<String>): List<Site> {
        val byId = list.associateBy { it.id }
        val ordered = ids.distinct().mapNotNull { byId[it] }
        return ordered + list.filter { it.id !in ids }
    }

    fun withMissing(list: List<Site>, defaults: List<Site>): List<Site> =
        list + defaults.filter { fallback -> list.none { it.id == fallback.id } }

    fun matches(label: String, query: String): Boolean =
        query.isBlank() || label.contains(query.trim(), ignoreCase = true)

    fun newId(now: Long, taken: Set<String>): String {
        var candidate = now
        while ("u$candidate" in taken) candidate++
        return "u$candidate"
    }

    fun cleanSelectors(text: String): String =
        text.filter { it != '{' && it != '}' && it != '<' && it != ';' }

    fun normalizeUrl(input: String): String? {
        val text = input.trim()
        if (text.isEmpty() || text.any { it.isWhitespace() }) return null
        val full = if (text.contains("://")) text else "https://$text"
        val uri = try {
            URI(full)
        } catch (e: URISyntaxException) {
            return null
        }
        val scheme = uri.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") return null
        val host = uri.host
        if (host.isNullOrEmpty()) return null
        if (!host.contains('.') && host != "localhost") return null
        return "https" + full.substring(full.indexOf("://"))
    }
}
