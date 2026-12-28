package com.zerox00.browser.web

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class PullState {
    var pull by mutableFloatStateOf(0f)
    var refreshing by mutableStateOf(false)
}

internal class PullGesture(
    private val state: PullState,
    private val threshold: Float,
    private val allowed: () -> Boolean,
    private val refresh: () -> Unit,
) {
    private var startX = 0f
    private var startY = 0f
    private var touch = 0
    private var eligible = false

    @SuppressLint("ClickableViewAccessibility")
    fun attach(view: WebView) {
        view.setOnTouchListener { _, event ->
            handle(view, event)
            false
        }
    }

    private fun handle(view: WebView, event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> begin(view, event)
            MotionEvent.ACTION_MOVE -> drag(view, event)
            MotionEvent.ACTION_UP -> release()
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> cancel()
        }
    }

    private fun begin(view: WebView, event: MotionEvent) {
        cancel()
        if (state.refreshing || !allowed() || view.scrollY > 0 || view.width == 0 || view.height == 0) return
        startX = event.x
        startY = event.y
        val id = touch
        val x = event.x / view.width
        val y = event.y / view.height
        view.evaluateJavascript("($AT_TOP)($x,$y)") { if (id == touch) eligible = it == "true" }
    }

    private fun drag(view: WebView, event: MotionEvent) {
        if (!eligible) return
        val next = PullMath.progress(event.x - startX, event.y - startY, threshold)
        if (next >= PullMath.ARMED && state.pull < PullMath.ARMED) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        state.pull = next
    }

    private fun release() {
        val armed = eligible && state.pull >= PullMath.ARMED
        cancel()
        if (armed && allowed()) {
            state.refreshing = true
            refresh()
        }
    }

    private fun cancel() {
        touch++
        eligible = false
        state.pull = 0f
    }

    private companion object {
        const val AT_TOP = "function(fx,fy){" +
            "var e=document.elementFromPoint(fx*innerWidth,fy*innerHeight);" +
            "if(e&&/^(IFRAME|INPUT|TEXTAREA|CANVAS)$/.test(e.tagName))return false;" +
            "if(document.scrollingElement&&document.scrollingElement.scrollTop>0)return false;" +
            "while(e){if(e.scrollHeight>e.clientHeight+1){var s=getComputedStyle(e);" +
            "if(/(auto|scroll)/.test(s.overflowY)){" +
            "var t=s.flexDirection==='column-reverse'?e.scrollTop+e.scrollHeight-e.clientHeight:e.scrollTop;" +
            "if(t>1)return false}}" +
            "e=e.parentElement||(e.getRootNode&&e.getRootNode().host)||null}" +
            "return true}"
    }
}
