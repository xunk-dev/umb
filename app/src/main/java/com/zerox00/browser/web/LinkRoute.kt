package com.zerox00.browser.web

import android.content.Context
import android.content.Intent
import com.zerox00.browser.sites.Site
import java.net.URI
import java.net.URISyntaxException

internal object LinkRoute {
    data class Hit(val site: Site, val url: String)

    fun match(link: String, sites: List<Site>): Hit? {
        val host = hostOf(link) ?: return null
        val site = sites.firstOrNull { direct(it, host) }
            ?: sites.firstOrNull { owns(it, host) }
            ?: return null
        return Hit(site, link)
    }

    fun allowedFor(site: Site, link: String): Boolean {
        val host = hostOf(link) ?: return false
        return owns(site, host)
    }

    private fun direct(site: Site, host: String): Boolean {
        val own = SiteFamily.hostOf(site.url)
        if (own.isEmpty() || own == RequestFilter.ASSET_HOST) return false
        val short = if (site.key == "messenger") setOf("fb.com", "m.me") else emptySet()
        return SiteFamily.allows(short + SiteFamily.baseOf(own), host)
    }

    private fun owns(site: Site, host: String): Boolean {
        val own = SiteFamily.hostOf(site.url)
        if (own.isEmpty() || own == RequestFilter.ASSET_HOST) return false
        return SiteFamily.allows(SiteFamily.bases(own, site.key), host)
    }

    private fun hostOf(link: String): String? {
        val uri = try {
            URI(link.trim())
        } catch (e: URISyntaxException) {
            return null
        }
        if (uri.scheme?.lowercase() != "https" || uri.userInfo != null) return null
        return uri.host?.lowercase()?.takeIf { it.contains('.') }
    }
}

fun openLink(context: Context, link: String, sites: List<Site>): Intent? =
    LinkRoute.match(link, sites)?.let { BrowserActivity.intent(context, it.site.id, it.url) }
