package com.zerox00.browser.web

import android.content.Context
import com.zerox00.browser.ghost.GhostStore

internal object GhostRotate {
    private val waiting = ArrayList<() -> Unit>()
    private var clearing = false

    fun check(context: Context, then: () -> Unit) {
        if (clearing) {
            waiting += then
            return
        }
        val store = GhostStore(context)
        if (!store.rotateIfDue(System.currentTimeMillis()) || !store.rotateClears()) return then()
        clearing = true
        waiting += then
        ClearSession.run {
            clearing = false
            val ready = waiting.toList()
            waiting.clear()
            ready.forEach { it() }
        }
    }
}
