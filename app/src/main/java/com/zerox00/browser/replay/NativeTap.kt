package com.zerox00.browser.replay

import android.os.SystemClock
import android.view.MotionEvent
import android.webkit.WebView

internal object NativeTap {
    private const val PRESS_MS = 50L

    fun scale(viewWidth: Int, vw: Double): Float = if (vw > 0.0 && viewWidth > 0) (viewWidth / vw).toFloat() else 1f

    fun tap(view: WebView, x: Float, y: Float, vw: Double) {
        val factor = scale(view.width, vw)
        val down = SystemClock.uptimeMillis()
        send(view, MotionEvent.ACTION_DOWN, down, down, x * factor, y * factor)
        send(view, MotionEvent.ACTION_UP, down, down + PRESS_MS, x * factor, y * factor)
    }

    private fun send(view: WebView, action: Int, downTime: Long, eventTime: Long, x: Float, y: Float) {
        val event = MotionEvent.obtain(downTime, eventTime, action, x, y, 0)
        view.dispatchTouchEvent(event)
        event.recycle()
    }
}
