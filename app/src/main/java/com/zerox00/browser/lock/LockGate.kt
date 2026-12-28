package com.zerox00.browser.lock

import android.app.Activity
import android.content.Context
import android.os.Build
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
    private var ticket = 0
    private var waiting = false
    val covers = mutableSetOf<() -> Unit>()
    val opens = mutableSetOf<() -> Unit>()

    fun recreating() {
        if (visible > 0) holdUntil = SystemClock.elapsedRealtime() + RECREATE_MS
    }

    fun init(context: Context) {
        locked = LockStore(context).enabled()
    }

    fun leaving(forCode: Boolean): Int {
        waiting = forCode
        return ++ticket
    }

    fun awaitCode(asked: Int): Boolean {
        if (asked != ticket) return false
        waiting = true
        return true
    }

    private fun stay() {
        waiting = false
        ticket++
    }

    fun started(context: Context) {
        val first = visible == 0
        visible++
        if (!first) return stay()
        val now = SystemClock.elapsedRealtime()
        if (now <= holdUntil) {
            holdUntil = 0L
            leftAt = 0L
            return
        }
        val store = LockStore(context)
        val waited = waiting
        stay()
        if (store.enabled() && LockOps.expired(leftAt, now, LockOps.delayFor(store.delayMs(), waited))) {
            locked = true
            covers.toList().forEach { it() }
        }
    }

    fun stopped() {
        visible = (visible - 1).coerceAtLeast(0)
        if (visible == 0) leftAt = SystemClock.elapsedRealtime().coerceAtLeast(1L)
    }

    fun unlock() {
        locked = false
        leftAt = 0L
        opens.toList().forEach { it() }
    }

    fun disabled() {
        locked = false
        leftAt = 0L
        opens.toList().forEach { it() }
    }

    fun secure(activity: Activity) {
        val store = LockStore(activity)
        val secure = LockOps.secureWindow(locked, store.captureBlocked())
        if (Build.VERSION.SDK_INT >= 33) activity.setRecentsScreenshotEnabled(!secure && !store.enabled())
        if (secure) {
            activity.window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
