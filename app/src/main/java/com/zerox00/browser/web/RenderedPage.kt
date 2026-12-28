package com.zerox00.browser.web

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.webkit.HttpAuthHandler
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.zerox00.browser.ghost.GhostStore
import com.zerox00.browser.sites.Site
import java.io.ByteArrayInputStream
import kotlin.coroutines.resume
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONException

internal class RenderedHead(val siteName: String, val title: String, val icons: String)

internal object RenderedPage {
    private const val ROUNDS = 12
    private const val STEP_MS = 700L
    private const val STEADY = 3
    private const val REPLY_MS = 1500L
    private const val WIDTH = 412
    private const val HEIGHT = 892
    private const val PROFILE_KEY = "preview"
    private const val PROBE = """(function(){
        var pick=function(s){var e=document.querySelector(s);return e?e.getAttribute('content')||'':''};
        var icons=Array.prototype.map.call(document.querySelectorAll('link[rel*="icon"]'),function(e){
            return '<link rel="'+e.rel+'" sizes="'+(e.getAttribute('sizes')||'')+'" href="'+e.href+'">'}).join('');
        return [pick('meta[property="og:site_name"]')||pick('meta[name="application-name"]')||
            pick('meta[name="apple-mobile-web-app-title"]'),document.title||'',icons];
    })()"""

    suspend fun head(context: Context, site: Site): RenderedHead? {
        if (ProxyRoute.blocking()) return null
        val view = WebView(context)
        val isolated = SiteProfile.supported() && SiteProfile.assign(view, SiteProfile.nameOf(PROFILE_KEY))
        return try {
            prepare(view, site)
            view.loadUrl(site.url, GhostWeb.headers(context, site.key))
            watch(view)
        } finally {
            dispose(view, isolated)
        }
    }

    private suspend fun watch(view: WebView): RenderedHead? {
        var last: RenderedHead? = null
        var steady = 0
        repeat(ROUNDS) {
            delay(STEP_MS)
            val next = read(view) ?: return@repeat
            if (next.siteName.isNotBlank()) return next
            steady = if (next.title.isNotBlank() && next.title == last?.title) steady + 1 else 0
            last = next
            if (steady >= STEADY) return next
        }
        return last
    }

    private suspend fun read(view: WebView): RenderedHead? = withTimeoutOrNull(REPLY_MS) {
        suspendCancellableCoroutine { continuation ->
            view.evaluateJavascript(PROBE) { raw ->
                if (continuation.isActive) continuation.resume(parse(raw))
            }
        }
    }

    private fun parse(raw: String?): RenderedHead? = try {
        val values = JSONArray(raw.orEmpty())
        RenderedHead(values.optString(0), values.optString(1), values.optString(2))
    } catch (e: JSONException) {
        null
    }

    @SuppressLint("SetJavaScriptEnabled", "RestrictedApi")
    private fun prepare(view: WebView, site: Site) {
        val context = view.context
        val settings = view.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.blockNetworkImage = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.userAgentString = WebSetup.agentFor(context, site)
        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
            WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet())
        }
        val script = GhostStore(context).loadFor(site.key).script(ProxyRoute.wanted() || VpnGuard.enabled)
        if (script.isNotEmpty() && WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(view, script, setOf("*"))
        }
        view.webViewClient = Guarded()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(HEIGHT, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, WIDTH, HEIGHT)
    }

    private fun dispose(view: WebView, isolated: Boolean) {
        view.stopLoading()
        if (isolated) SiteProfile.cookies(view).removeAllCookies(null)
        view.destroy()
    }

    private class Guarded : WebViewClient() {
        override fun onReceivedHttpAuthRequest(view: WebView, handler: HttpAuthHandler, host: String, realm: String) {
            if (!ProxyAuth.answer(view.context, host, handler)) super.onReceivedHttpAuthRequest(view, handler, host, realm)
        }

        override fun onPageCommitVisible(view: WebView, url: String?) = ProxyAuth.reset()

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
            request.url.scheme != "https"

        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
            if (ProxyRoute.blocking()) WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0))) else null
    }
}
