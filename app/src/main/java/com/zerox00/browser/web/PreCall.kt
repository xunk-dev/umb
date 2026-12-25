package com.zerox00.browser.web

import android.webkit.JsPromptResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal object PreCall {
    const val TOKEN = "__mx_precall"

    class Request(val host: String, val video: Boolean, val result: JsPromptResult)

    var pending by mutableStateOf<Request?>(null)
        private set

    fun ask(host: String, video: Boolean, result: JsPromptResult) {
        answer(false)
        pending = Request(host, video, result)
    }

    fun answer(go: Boolean) {
        val request = pending ?: return
        pending = null
        request.result.confirm(if (go) "go" else "stop")
    }
}
