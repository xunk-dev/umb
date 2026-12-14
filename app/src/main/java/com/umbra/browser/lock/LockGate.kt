package com.umbra.browser.lock

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object LockGate {
    var locked by mutableStateOf(false)
        private set
    private const val RECREATE_MS = 3000L
    private var visible = 0
    private var leftAt = 0L
    private var holdUntil = 0L

    fun recreating() {
        holdUntil = SystemClock.elapsedRealtime() + RECREATE_MS
    }

    fun init(context: Context) {
        locked = LockStore(context).enabled()
    }

    fun started(context: Context) {
        val first = visible == 0
        visible++
        if (!first) return
        val now = SystemClock.elapsedRealtime()
        if (now <= holdUntil) {
            leftAt = 0L
            return
        }
        val store = LockStore(context)
        if (store.enabled() && LockOps.expired(leftAt, now, store.delayMs())) locked = true
    }

    fun stopped() {
        visible = (visible - 1).coerceAtLeast(0)
        if (visible == 0) leftAt = SystemClock.elapsedRealtime().coerceAtLeast(1L)
    }

    fun unlock() {
        locked = false
        leftAt = 0L
    }

    fun disabled() {
        locked = false
        leftAt = 0L
    }

    fun secure(activity: Activity) {
        if (LockStore(activity).enabled()) {
            activity.window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
