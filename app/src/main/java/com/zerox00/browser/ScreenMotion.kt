package com.zerox00.browser

import android.app.Activity
import androidx.annotation.StyleRes
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.zerox00.browser.designsystem.components.SmoothEase
import com.zerox00.browser.designsystem.components.systemAnimationsOn

internal const val TAB_MS = 300
private const val TAB_FADE_MS = 220
private const val TAB_DELAY_MS = 60
private const val TAB_LEAVE_MS = 150

internal fun tabSwitch(motion: Boolean, forward: Boolean, rtl: Boolean): ContentTransform {
    if (!motion) return EnterTransition.None togetherWith ExitTransition.None
    val side = (if (forward) 1 else -1) * (if (rtl) -1 else 1)
    val enter = fadeIn(tween(TAB_FADE_MS, TAB_DELAY_MS)) +
        slideInHorizontally(tween(TAB_MS, easing = SmoothEase)) { side * it / 10 }
    val exit = fadeOut(tween(TAB_LEAVE_MS)) +
        slideOutHorizontally(tween(TAB_FADE_MS, easing = SmoothEase)) { -side * it / 14 }
    return enter togetherWith exit
}

internal fun Activity.applyTransitionStyle(@StyleRes moving: Int) {
    window.setWindowAnimations(if (systemAnimationsOn(contentResolver)) moving else R.style.Transitions_Still)
}
