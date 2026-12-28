package com.zerox00.browser.web

import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

internal object MicBridge {
    private const val NAME = "MxBridge"

    fun install(view: WebView, bases: Set<String>, onSignal: (MicSignal) -> Unit): Boolean {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return false
        val rules = bases.flatMap { listOf("https://$it", "https://*.$it") }.toSet()
        return try {
            WebViewCompat.removeWebMessageListener(view, NAME)
            WebViewCompat.addWebMessageListener(view, NAME, rules) { _, message, _, _, _ ->
                val data = message.data.orEmpty()
                val site = view.tag?.toString()
                if (data.startsWith("read|")) {
                    if (site != null) SiteSeen.of(site).reads.add(data.substringAfter('|').take(16))
                } else {
                    MicSignal.parse(data)?.let(onSignal)
                }
            }
            true
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    fun remove(view: WebView) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return
        try {
            WebViewCompat.removeWebMessageListener(view, NAME)
        } catch (e: IllegalArgumentException) {
            return
        }
    }
}
