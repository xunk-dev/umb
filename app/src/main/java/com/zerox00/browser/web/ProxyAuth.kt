package com.zerox00.browser.web

import android.content.Context
import android.webkit.HttpAuthHandler

internal object ProxyAuth {
    private const val LIMIT = 3
    private var tries = 0

    fun hostMatches(challenger: String, proxyUrl: String): Boolean {
        val want = ProxyUrl.split(proxyUrl)?.host ?: return false
        val got = challenger.trim().lowercase()
        return got == want || got == "[$want]" || got.startsWith("$want:") || got.startsWith("[$want]:")
    }

    fun answer(context: Context, host: String, handler: HttpAuthHandler): Boolean {
        val store = ProxyStore(context)
        if (!store.on || !hostMatches(host, store.url)) return false
        val login = store.credentials()
        if (login == null || tries >= LIMIT) {
            handler.cancel()
            return true
        }
        tries++
        handler.proceed(login.first, login.second)
        return true
    }

    fun reset() {
        tries = 0
    }
}
