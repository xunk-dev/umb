package com.umbra.browser.web

import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

internal object MicBridge {
    private const val NAME = "MxBridge"

    fun install(view: WebView, bases: Set<String>, onSignal: (MicSignal) -> Unit): Boolean {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return false
        val rules = bases.flatMap { listOf("https://$it", "https://*.$it", "http://$it", "http://*.$it") }.toSet()
        return try {
            WebViewCompat.removeWebMessageListener(view, NAME)
            WebViewCompat.addWebMessageListener(view, NAME, rules) { _, message, _, _, _ ->
                message.data?.let { MicSignal.parse(it) }?.let(onSignal)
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
