package com.umbra.browser.replay

import android.webkit.WebView
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

internal object ReplayBridge {
    private const val NAME = "MxReplay"

    fun supported(): Boolean = WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)

    fun install(view: WebView, bases: Set<String>, onMessage: (String, JavaScriptReplyProxy) -> Unit): Boolean {
        if (!supported()) return false
        val rules = bases.flatMap { listOf("https://$it", "https://*.$it", "http://$it", "http://*.$it") }.toSet()
        return try {
            WebViewCompat.removeWebMessageListener(view, NAME)
            WebViewCompat.addWebMessageListener(view, NAME, rules) { _, message, _, mainFrame, reply ->
                if (mainFrame) message.data?.let { onMessage(it, reply) }
            }
            true
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    fun remove(view: WebView) {
        if (!supported()) return
        try {
            WebViewCompat.removeWebMessageListener(view, NAME)
        } catch (e: IllegalArgumentException) {
            return
        }
    }
}
