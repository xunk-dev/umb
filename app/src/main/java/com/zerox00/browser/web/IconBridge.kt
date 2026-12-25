package com.zerox00.browser.web

import android.content.Context
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.zerox00.browser.sites.IconStore
import com.zerox00.browser.sites.Site

internal object IconBridge {
    private const val NAME = "MxIcon"

    fun install(view: WebView, bases: Set<String>, site: Site) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return
        remove(view)
        val context = view.context.applicationContext
        if (IconStore.sharp(context, site)) return
        val rules = bases.flatMap { listOf("https://$it", "https://*.$it") }.toSet()
        try {
            WebViewCompat.addWebMessageListener(view, NAME, rules) { _, message, _, mainFrame, _ ->
                if (mainFrame) message.data?.let { IconStore.save(context, site, it) }
            }
        } catch (e: IllegalArgumentException) {
            return
        }
    }

    fun remove(view: WebView) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.removeWebMessageListener(view, NAME)
        }
    }

    fun request(view: WebView, context: Context) {
        val script = context.assets.open("zerox/icon.js").bufferedReader().use { it.readText() }
        view.evaluateJavascript(script, null)
    }
}
