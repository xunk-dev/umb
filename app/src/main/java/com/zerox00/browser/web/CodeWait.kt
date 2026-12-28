package com.zerox00.browser.web

import android.webkit.WebView
import com.zerox00.browser.lock.LockGate

internal object CodeWait {
    private var source: String? = null

    fun note(popupOpen: Boolean, view: WebView?) {
        val ticket = LockGate.leaving(popupOpen)
        if (popupOpen && view != null) KeepAlive.begin(view.context.applicationContext)
        if (popupOpen || view == null) return
        val script = source ?: view.context.assets.open("zerox/code_wait.js").bufferedReader().use { it.readText() }
        source = script
        val app = view.context.applicationContext
        view.evaluateJavascript(script) {
            if (it == "true" && LockGate.awaitCode(ticket)) KeepAlive.begin(app)
        }
    }
}
