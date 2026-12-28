package com.zerox00.browser.web

import android.content.Context
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Build
import android.webkit.SslErrorHandler
import android.webkit.HttpAuthHandler
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.zerox00.browser.R
import com.zerox00.browser.sites.Site
import java.io.ByteArrayInputStream

internal class ZeroClient(
    private val appContext: Context,
    private val loader: WebViewAssetLoader,
    var fallbackScript: String?,
    private val site: Site,
    private val onGone: () -> Unit,
    private val onFailed: () -> Unit,
    private val onVisible: () -> Unit,
) : WebViewClient() {
    private var fresh = true
    private var painted = false
    private var lastFallback: String? = null
    private val retry = LoadRetry()
    private val bases = SiteFamily.bases(SiteFamily.hostOf(site.url), site.key)

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        loader.shouldInterceptRequest(request.url)?.let { return it }
        if (ProxyRoute.blocking()) return proxyDown(request)
        GhostWorkers.intercept(request)?.let { return it }
        val url = request.url
        LiveRecord.note(site.id, url.toString())
        val accept = request.requestHeaders["Accept"]
        val blocked = RequestFilter.blocks(url.host.orEmpty(), url.path.orEmpty(), accept, site.block)
        if (url.scheme == "https" || url.scheme == "http") {
            if (url.host != RequestFilter.ASSET_HOST) SiteSeen.request(site.id, url.host, blocked)
        }
        if (blocked) PageTrace.add(site.id, TraceKind.BLOCK, url.host.orEmpty())
        return if (blocked) emptyResponse() else null
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val url = request.url
        val web = url.scheme == "http" || url.scheme == "https"
        if (!web) return swallow(view, request)
        if (!request.isForMainFrame) return false
        if (AppLinks.isStore(url.host.orEmpty(), url.path.orEmpty())) return true
        return false
    }

    private fun swallow(view: WebView, request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame) return true
        val link = request.url.toString()
        if (request.hasGesture() && AppLinks.isHandoff(link)) {
            AppLinks.handoff(view.context, link)
            return true
        }
        val target = AppLinks.fallback(request.url.toString()) ?: return true
        if (target == lastFallback || !SiteFamily.allows(bases, SiteFamily.hostOf(target))) return true
        lastFallback = target
        view.post { if (view.isAttachedToWindow) view.loadUrl(target) }
        return true
    }

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
        painted = false
        PageTrace.add(site.id, TraceKind.PAGE, "start $url")
        PageTrace.probe(view, site.id)
        fallbackScript?.let { view.evaluateJavascript(it, null) }
    }

    override fun onReceivedHttpAuthRequest(view: WebView, handler: HttpAuthHandler, host: String, realm: String) {
        if (ProxyAuth.answer(view.context, host, handler) || HttpLogin.ask(view, handler, host)) return
        super.onReceivedHttpAuthRequest(view, handler, host, realm)
    }

    override fun onPageCommitVisible(view: WebView, url: String?) {
        PageTrace.add(site.id, TraceKind.PAGE, "visible $url")
        painted = true
        retry.reset()
        lastFallback = null
        ProxyAuth.reset()
        onVisible()
    }

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        val main = if (request.isForMainFrame) "main" else "sub"
        PageTrace.add(site.id, TraceKind.NET, "$main ${error.errorCode} ${error.description} ${request.url}")
        if (!request.isForMainFrame) return
        if (error.errorCode == WebViewClient.ERROR_UNKNOWN) {
            if (!painted) onFailed()
            return
        }
        if (error.errorCode == WebViewClient.ERROR_UNSUPPORTED_SCHEME) return
        if (error.errorCode !in RETRYABLE) return onFailed()
        val delay = retry.next() ?: return onFailed()
        val target = request.url.toString()
        view.postDelayed({ if (view.isAttachedToWindow) view.loadUrl(target) }, delay)
    }

    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
        val main = if (request.isForMainFrame) "main" else "sub"
        PageTrace.add(site.id, TraceKind.HTTP, "$main ${errorResponse.statusCode} ${request.url}")
    }

    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
        PageTrace.add(site.id, TraceKind.SSL, "code=${error.primaryError} ${error.url}")
        handler.cancel()
        if (!painted && error.url == view.url) onFailed()
    }

    override fun onPageFinished(view: WebView, url: String?) {
        if (!fresh || url == "about:blank") return
        fresh = false
        view.clearHistory()
    }

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        val crashed = if (Build.VERSION.SDK_INT >= 26) detail.didCrash().toString() else "unknown"
        PageTrace.add(site.id, TraceKind.CRASH, "renderer gone, crashed=$crashed")
        onGone()
        return true
    }

    private companion object {
        const val PROXY_PAGE_HEAD = "<meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width\">" +
            "<body style=\"background:#0e0e10;color:#ddd;font:16px sans-serif;padding:24px;line-height:1.6\">"
        val RETRYABLE = setOf(
            WebViewClient.ERROR_HOST_LOOKUP,
            WebViewClient.ERROR_CONNECT,
            WebViewClient.ERROR_TIMEOUT,
            WebViewClient.ERROR_IO,
        )
    }

    private fun proxyDown(request: WebResourceRequest): WebResourceResponse {
        val text = android.text.TextUtils.htmlEncode(appContext.getString(if (VpnGuard.blocks()) R.string.vpn_blocked else R.string.proxy_blocked))
        val retry = android.text.TextUtils.htmlEncode(appContext.getString(R.string.browser_retry))
        val link = "<p><a href=\"\" style=\"display:inline-block;padding:12px 28px;border-radius:26px;background:#c8102e;color:#fff;text-decoration:none\">$retry</a></p>"
        val page = if (request.isForMainFrame) PROXY_PAGE_HEAD + text + link else ""
        return WebResourceResponse("text/html", "utf-8", 503, "Service Unavailable", emptyMap(), ByteArrayInputStream(page.toByteArray()))
    }

    private fun emptyResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", 204, "No Content", emptyMap(), ByteArrayInputStream(ByteArray(0)))
}
