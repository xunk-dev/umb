package com.zerox00.browser.web

import java.net.URI
import java.net.URISyntaxException

internal object SiteFamily {
    private val related = mapOf(
        "instagram" to setOf("facebook.com", "fb.com", "instagr.am"),
        "messenger" to setOf("facebook.com", "fb.com", "m.me"),
        "whatsapp" to setOf("facebook.com", "wa.me"),
        "x" to setOf("twitter.com"),
        "discord" to setOf("discordapp.com", "discord.gg"),
        "telegram" to setOf("t.me", "telegram.me"),
        "snapchat" to setOf("snap.com", "sc-cdn.net"),
        "tiktok" to setOf("tiktokcdn.com", "tiktokv.com", "ttwstatic.com"),
        "reddit" to setOf("redd.it", "redditstatic.com", "redditmedia.com"),
        "slack" to setOf("slack-edge.com", "slack-msgs.com"),
        "linkedin" to setOf("licdn.com"),
    )
    private val secondLevel = setOf("co", "com", "org", "net", "gov", "ac", "edu")
    private val shared = listOf(
        "github.io", "gitlab.io", "vercel.app", "netlify.app", "pages.dev", "workers.dev",
        "herokuapp.com", "web.app", "firebaseapp.com", "blogspot.com", "wordpress.com",
        "glitch.me", "onrender.com", "fly.dev", "azurewebsites.net", "appspot.com",
        "ngrok.io", "ngrok-free.app", "repl.co", "surge.sh", "myshopify.com", "wixsite.com",
    )

    fun hostOf(url: String): String = try {
        URI(url).host.orEmpty().lowercase()
    } catch (e: URISyntaxException) {
        ""
    }

    fun bases(siteHost: String, key: String): Set<String> =
        setOf(baseOf(siteHost)) + related[key].orEmpty()

    fun allows(bases: Set<String>, host: String): Boolean {
        val lower = host.lowercase()
        return bases.any { lower == it || lower.endsWith(".$it") }
    }

    fun trusts(bases: Set<String>, url: String?): Boolean {
        if (url == null || !url.startsWith("https://")) return false
        val authority = url.removePrefix("https://").takeWhile { it != '/' && it != '?' && it != '#' && it != '\\' }
        val host = authority.substringAfterLast('@').substringBefore(':')
        return host.equals(RequestFilter.ASSET_HOST, ignoreCase = true) || allows(bases, host)
    }

    private fun sharedBase(host: String): String? {
        val suffix = shared.firstOrNull { host == it || host.endsWith(".$it") } ?: return null
        if (host == suffix) return host
        val owner = host.removeSuffix(".$suffix").substringAfterLast('.')
        return "$owner.$suffix"
    }

    fun baseOf(host: String): String {
        sharedBase(host.lowercase())?.let { return it }
        val labels = host.lowercase().split('.')
        if (labels.size <= 2 || labels.all { part -> part.all { it.isDigit() } }) return host.lowercase()
        val last = labels.last()
        val keep = if (last.length == 2 && labels[labels.size - 2] in secondLevel) 3 else 2
        return labels.takeLast(keep).joinToString(".")
    }
}
