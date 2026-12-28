package com.zerox00.browser.web

import android.content.Context
import android.content.MutableContextWrapper
import android.os.Looper
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import com.zerox00.browser.R
import com.zerox00.browser.sites.Site
import java.util.WeakHashMap

internal object WebPool {
    private val wrappers = WeakHashMap<WebView, MutableContextWrapper>()
    private val isolated = WeakHashMap<WebView, String>()
    private var spare: WebView? = null

    fun warmLater(app: Context) {
        Looper.myQueue().addIdleHandler {
            if (spare == null) spare = build(app)
            false
        }
    }

    fun take(host: Context, site: Site): WebView {
        val slots = AccountSlots(host)
        val slot = slots.current(site.key)
        SiteProfile.nameFor(host, site.key, slot)?.let { name -> separate(host, name)?.let { return it } }
        if (slot > 0) {
            slots.reset(site.key)
            Toast.makeText(host, R.string.accounts_failed, Toast.LENGTH_LONG).show()
            return take(host, site)
        }
        val view = spare ?: build(host.applicationContext)
        spare = null
        wrappers[view]?.baseContext = host
        return view
    }

    private fun separate(host: Context, name: String): WebView? {
        val wrapper = MutableContextWrapper(host.applicationContext)
        val view = WebView(wrapper)
        if (!SiteProfile.assign(view, name)) {
            view.destroy()
            return null
        }
        view.webViewClient = idleClient()
        wrappers[view] = wrapper
        isolated[view] = name
        wrapper.baseContext = host
        return view
    }

    fun release(view: WebView, app: Context) {
        (view.parent as? ViewGroup)?.removeView(view)
        if (isolated.remove(view) != null) return view.destroy()
        view.stopLoading()
        view.onPause()
        view.loadUrl("about:blank")
        view.clearHistory()
        view.clearCache(false)
        view.webViewClient = idleClient()
        view.webChromeClient = null
        wrappers[view]?.baseContext = app
        if (spare == null) {
            spare = view
        } else {
            view.destroy()
        }
    }

    fun drop() {
        spare?.destroy()
        spare = null
    }

    private fun idleClient(): WebViewClient = object : WebViewClient() {
        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            if (view === spare) drop()
            return true
        }
    }

    private fun build(app: Context): WebView {
        val wrapper = MutableContextWrapper(app)
        return WebView(wrapper).also {
            it.webViewClient = idleClient()
            wrappers[it] = wrapper
        }
    }
}
