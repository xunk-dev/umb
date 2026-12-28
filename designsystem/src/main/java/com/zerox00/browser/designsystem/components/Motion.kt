package com.zerox00.browser.designsystem.components

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo

val LocalMotionPaused = compositionLocalOf { false }

@Composable
fun MotionBox(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.(running: Boolean) -> Unit,
) {
    val allowed = rememberMotionAllowed()
    var onScreen by remember { mutableStateOf(true) }
    Box(modifier.onGloballyPositioned { onScreen = it.isOnScreen() }, contentAlignment) {
        content(allowed && onScreen)
    }
}

@Composable
fun rememberMotionAllowed(): Boolean {
    val systemOn = rememberSystemAnimations()
    val focused = LocalWindowInfo.current.isWindowFocused
    return systemOn && focused && !LocalMotionPaused.current
}

@Composable
fun rememberLoop(
    running: Boolean,
    millis: Int,
    from: Float = 0f,
    to: Float = 1f,
    easing: Easing = LinearEasing,
    reverse: Boolean = false,
): State<Float> =
    if (running) {
        val mode = if (reverse) RepeatMode.Reverse else RepeatMode.Restart
        rememberInfiniteTransition(label = "loop").animateFloat(from, to, infiniteRepeatable(tween(millis, easing = easing), mode), label = "loop")
    } else {
        remember(from) { mutableFloatStateOf(from) }
    }

@Composable
private fun rememberSystemAnimations(): Boolean {
    val resolver = LocalContext.current.contentResolver
    var on by remember { mutableStateOf(animatorScale(resolver) > 0f) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                on = animatorScale(resolver) > 0f
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return on
}

fun systemAnimationsOn(resolver: ContentResolver): Boolean = animatorScale(resolver) > 0f

private fun animatorScale(resolver: ContentResolver): Float =
    Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)

private fun LayoutCoordinates.isOnScreen(): Boolean {
    if (!isAttached) return false
    val own = boundsInWindow()
    return !own.isEmpty && own.overlaps(findRootCoordinates().boundsInWindow())
}
