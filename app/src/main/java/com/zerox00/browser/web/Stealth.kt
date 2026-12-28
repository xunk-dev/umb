package com.zerox00.browser.web

import android.content.Context
import android.webkit.WebView
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.util.WeakHashMap

internal object Stealth {
    private val DOMAINS = setOf("instagram.com", "facebook.com", "messenger.com", "discord.com", "x.com", "slack.com", "whatsapp.com")

    private class Page(val key: String, val rules: Set<String>, var script: ScriptHandler? = null)

    private val pages = WeakHashMap<WebView, Page>()

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("stealth", Context.MODE_PRIVATE)

    fun supports(url: String): Boolean {
        val host = SiteFamily.hostOf(url)
        return DOMAINS.any { host == it || host.endsWith(".$it") }
    }

    fun enabled(context: Context, key: String): Boolean = prefs(context).getBoolean(key, false)

    fun install(view: WebView, bases: Set<String>, key: String) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        pages.remove(view)?.script?.remove()
        val page = Page(key, bases.flatMap { listOf("https://$it", "https://*.$it") }.toSet())
        pages[view] = page
        apply(view, page)
    }

    fun toggle(context: Context, key: String) {
        prefs(context).edit().putBoolean(key, !enabled(context, key)).apply()
        pages.filterValues { it.key == key }.forEach { (view, page) -> apply(view, page) }
    }

    private fun apply(view: WebView, page: Page) {
        page.script?.remove()
        page.script = null
        if (!enabled(view.context, page.key)) return
        val code = view.context.assets.open("zerox/stealth.js").bufferedReader().use { it.readText() }
        runCatching { page.script = WebViewCompat.addDocumentStartJavaScript(view, code, page.rules) }
    }
}
