package com.umbra.browser.web

import android.content.Context
import com.umbra.browser.ghost.GhostStore

internal object GhostRotate {
    fun check(context: Context) {
        val store = GhostStore(context)
        if (store.rotateIfDue(System.currentTimeMillis()) && store.rotateClears()) ClearSession.run {}
    }
}
