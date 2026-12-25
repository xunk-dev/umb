package com.zerox00.browser.web

import android.content.Context
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONException
import org.json.JSONObject

internal data class PageNotice(val title: String, val body: String)

internal object NotifyBridge {
    private const val NAME = "MxNotify"

    fun script(context: Context): String {
        if (!Notifier.enabled(context)) return ""
        return "\n" + context.assets.open("zerox/notify.js").bufferedReader().use { it.readText() }
    }

    fun install(view: WebView, bases: Set<String>, onNotice: (PageNotice) -> Unit) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return
        val rules = bases.flatMap { listOf("https://$it", "https://*.$it") }.toSet()
        try {
            remove(view)
            WebViewCompat.addWebMessageListener(view, NAME, rules) { _, message, _, mainFrame, _ ->
                if (mainFrame) message.data?.let { parse(it) }?.let(onNotice)
            }
        } catch (e: IllegalArgumentException) {
            return
        }
    }

    fun remove(view: WebView) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return
        WebViewCompat.removeWebMessageListener(view, NAME)
    }

    private fun parse(text: String): PageNotice? = try {
        val json = JSONObject(text)
        PageNotice(json.optString("title").take(100), json.optString("body").take(200))
    } catch (e: JSONException) {
        null
    }
}
