package com.zerox00.browser

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zerox00.browser.web.ProxyApply
import com.zerox00.browser.web.ProxyResult
import com.zerox00.browser.web.ProxyStore
import com.zerox00.browser.web.ProxyUrl

internal class ProxyForm(private val store: ProxyStore) {
    var on by mutableStateOf(store.on)
    var fields by mutableStateOf(ProxyFields.of(store.url))
    var user by mutableStateOf(store.user)
    var password by mutableStateOf("")
    var saved by mutableStateOf(store.hasPassword)
    var status by mutableStateOf(ProxyApply.last?.let(::statusText))

    val valid: Boolean get() = ProxyUrl.split(fields.url()) != null

    val savable: Boolean get() = valid || (!on && fields.url().isEmpty())

    fun restore() {
        fields = ProxyFields.of(store.url)
        user = store.user
        password = ""
    }

    fun submit(want: Boolean): Boolean {
        val url = fields.url()
        val stored = store.save(want, url, user, password.ifEmpty { null })
        if (!stored) {
            status = R.string.proxy_secret_failed
        } else {
            ProxyApply.apply(store) { result ->
                if (want && result != ProxyResult.APPLIED) {
                    store.save(false, url, user)
                    ProxyApply.apply(store) { }
                }
                on = store.on
                status = statusText(result)
            }
        }
        password = ""
        user = store.user
        saved = store.hasPassword
        return stored
    }
}

private fun statusText(result: ProxyResult): Int = when (result) {
    ProxyResult.APPLIED -> R.string.proxy_applied
    ProxyResult.CLEARED -> R.string.proxy_cleared
    ProxyResult.UNSUPPORTED -> R.string.proxy_unsupported
    ProxyResult.INVALID -> R.string.proxy_invalid
}
