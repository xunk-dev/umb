package com.zerox00.browser.web

import android.app.Activity
import com.zerox00.browser.lock.LockGate
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class Fullscreen(private val activity: Activity) {
    private var holder: FrameLayout? = null
    private var done: WebChromeClient.CustomViewCallback? = null

    val active: Boolean get() = holder != null

    fun show(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (holder != null || LockGate.locked) {
            callback.onCustomViewHidden()
            return
        }
        val root = activity.window.decorView as ViewGroup
        val box = FrameLayout(activity).apply {
            setBackgroundColor(0xFF000000.toInt())
            addView(view, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
        }
        root.addView(box, ViewGroup.LayoutParams(-1, -1))
        holder = box
        done = callback
        bars().apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun exit(): Boolean {
        val box = holder ?: return false
        holder = null
        (box.parent as? ViewGroup)?.removeView(box)
        box.removeAllViews()
        bars().show(WindowInsetsCompat.Type.systemBars())
        val callback = done
        done = null
        callback?.onCustomViewHidden()
        return true
    }

    private fun bars() = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
}
