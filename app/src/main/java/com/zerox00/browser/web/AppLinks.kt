package com.zerox00.browser.web

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLDecoder

internal object AppLinks {
    private val HANDOFF = setOf("tel", "mailto", "sms", "geo")

    fun isHandoff(url: String): Boolean = url.substringBefore(':', "").lowercase() in HANDOFF

    fun handoff(context: Context, url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }

    private val storeHosts = setOf(
        "market.android.com",
        "apps.apple.com",
        "itunes.apple.com",
        "appgallery.huawei.com",
        "galaxystore.samsung.com",
        "app.adjust.com",
        "app.link",
        "onelink.me",
    )
    private const val FALLBACK = "S.browser_fallback_url="
    private const val MARK = "#Intent;"

    fun isStore(host: String, path: String): Boolean {
        val lower = host.lowercase()
        if (lower == "play.google.com") return path.startsWith("/store")
        return storeHosts.any { lower == it || lower.endsWith(".$it") }
    }

    fun fallback(intent: String): String? {
        if (!intent.startsWith("intent:", ignoreCase = true)) return null
        val parts = intent.substringAfter(MARK, "").split(';')
        val encoded = parts.firstOrNull { it.startsWith(FALLBACK) }?.removePrefix(FALLBACK)
        val decoded = encoded?.let { decode(it) }
        if (decoded != null && decoded.startsWith("https://")) return decoded
        return rebuilt(intent, parts)
    }

    private fun rebuilt(intent: String, parts: List<String>): String? {
        val scheme = parts.firstOrNull { it.startsWith("scheme=") }?.removePrefix("scheme=")
        if (scheme != "https") return null
        val rest = intent.substringBefore('#').removePrefix("intent:")
        return if (rest.startsWith("//") && rest.length > 2) "https:$rest" else null
    }

    private fun decode(text: String): String? = try {
        URLDecoder.decode(text, "UTF-8")
    } catch (e: IllegalArgumentException) {
        null
    }
}
