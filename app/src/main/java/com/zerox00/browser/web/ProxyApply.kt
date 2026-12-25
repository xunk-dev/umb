package com.zerox00.browser.web

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import java.util.concurrent.Executor

enum class ProxyResult { APPLIED, CLEARED, UNSUPPORTED, INVALID }

object ProxyApply {
    private val main = Executor { Handler(Looper.getMainLooper()).post(it) }

    @Volatile
    var last: ProxyResult? = null
        private set

    fun supported(): Boolean = WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)

    fun apply(store: ProxyStore, done: (ProxyResult) -> Unit) {
        ProxyRoute.expect(store.on)
        val report: (ProxyResult) -> Unit = {
            last = it
            done(it)
        }
        if (!supported()) return report(ProxyResult.UNSUPPORTED)
        if (!store.on) return clear(report)
        val rule = ProxyUrl.parse(store.url) ?: return report(ProxyResult.INVALID)
        val parts = ProxyUrl.split(store.url) ?: return report(ProxyResult.INVALID)
        try {
            val config = ProxyConfig.Builder().addProxyRule(rule).build()
            ProxyController.getInstance().setProxyOverride(config, main) {
                ProxyRoute.use(parts, store.credentials())
                report(ProxyResult.APPLIED)
            }
        } catch (e: IllegalArgumentException) {
            report(ProxyResult.INVALID)
        } catch (e: UnsupportedOperationException) {
            report(ProxyResult.UNSUPPORTED)
        }
    }

    fun restore(context: Context) {
        val store = ProxyStore(context)
        if (store.on) apply(store) {}
    }

    private fun clear(report: (ProxyResult) -> Unit) {
        try {
            ProxyController.getInstance().clearProxyOverride(main) { report(ProxyResult.CLEARED) }
        } catch (e: UnsupportedOperationException) {
            report(ProxyResult.UNSUPPORTED)
        }
    }
}
