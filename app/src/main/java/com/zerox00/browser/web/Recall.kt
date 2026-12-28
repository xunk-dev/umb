package com.zerox00.browser.web

import android.content.Context
import android.net.Uri
import android.webkit.WebView
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.Executors
import java.util.WeakHashMap

internal object Recall {
    private const val NAME = "MxRecall"
    private val worker = Executors.newSingleThreadExecutor()
    private val scripts = WeakHashMap<WebView, ScriptHandler>()

    fun install(view: WebView, bases: Set<String>, site: String) {
        val store = RecallStore(view.context.applicationContext, site)
        if (!store.enabled || !supported()) return
        val rules = bases.flatMap { listOf("https://$it", "https://*.$it") }.toSet()
        val code = kitScript(view.context, listOf("media_guard.js"), "recall.js")
        try {
            remove(view)
            WebViewCompat.addWebMessageListener(view, NAME, rules) { _, message, _: Uri, mainFrame, reply ->
                if (!mainFrame) return@addWebMessageListener
                val data = message.data ?: return@addWebMessageListener
                worker.execute {
                    handle(data, store)?.let { answer -> view.post { reply.postMessage(answer) } }
                }
            }
            scripts[view] = WebViewCompat.addDocumentStartJavaScript(view, code, rules)
        } catch (e: IllegalArgumentException) {
            return
        }
    }

    fun remove(view: WebView) {
        if (!supported()) return
        scripts.remove(view)?.remove()
        WebViewCompat.removeWebMessageListener(view, NAME)
    }

    private fun supported(): Boolean =
        WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) &&
            WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)

    private fun handle(data: String, store: RecallStore): String? = try {
        val json = JSONObject(data)
        when (json.getString("t")) {
            "ready" -> store.shape
            "open" -> null.also { store.files.open(json.getString("id"), json.optString("mime")) }
            "part" -> null.also { store.files.part(json.getString("id"), json.getString("data")) }
            "close" -> null.also { store.files.close(json.getString("id")) }
            "shape" -> null.also { store.shape = json.getString("shape").take(400) }
            "gone" -> null.also {
                val media = json.optJSONArray("media") ?: JSONArray()
                val names = List(minOf(media.length(), 8)) { media.getString(it) }
                val gone = Gone(
                    json.getString("chat").take(300), json.getString("text").take(2000), System.currentTimeMillis(), names,
                    json.optString("title").take(120), json.optString("before").take(2000), json.optString("after").take(2000),
                )
                store.update { it + gone }
            }
            else -> null
        }
    } catch (e: JSONException) {
        null
    } catch (e: IOException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }
}
