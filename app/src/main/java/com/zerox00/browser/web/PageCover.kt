package com.zerox00.browser.web

import android.view.View
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

internal const val STOP_SOUND = "window.__mx&&window.__mx.stop&&window.__mx.stop()"
private const val SILENCE = "window.__mx&&(window.__mx.disarm(),window.__mx.stop())"

internal fun coverPage(view: WebView, locked: Boolean) {
    view.importantForAccessibility =
        if (locked) View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS else View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
    if (WebViewFeature.isFeatureSupported(WebViewFeature.MUTE_AUDIO)) WebViewCompat.setAudioMuted(view, locked)
    if (locked) view.evaluateJavascript(SILENCE, null)
}
