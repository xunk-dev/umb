package com.zerox00.browser

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.SmoothEase
import com.zerox00.browser.designsystem.components.SpringyEase
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.theme.Theme
import kotlinx.coroutines.delay

private const val FLARE_REST = 0.33f

@Composable
fun Modifier.riseIn(index: Int, play: Boolean): Modifier {
    val motion = rememberMotionAllowed()
    val shown = remember { Animatable(if (play && motion) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (shown.value < 1f) {
            delay(minOf(index, 8) * 60L)
            shown.animateTo(1f, tween(300, easing = SmoothEase))
        }
    }
    return graphicsLayer {
        alpha = shown.value
        translationY = (1f - shown.value) * 24.dp.toPx()
    }
}

@Composable
fun Modifier.shrinkOut(leaving: Boolean): Modifier {
    val gone by animateFloatAsState(if (leaving) 1f else 0f, tween(260, easing = SmoothEase), label = "leave")
    return graphicsLayer {
        scaleX = 1f - 0.6f * gone
        scaleY = 1f - 0.6f * gone
        alpha = 1f - gone
    }
}

@Composable
fun Modifier.shake(key: Any?): Modifier {
    val motion = rememberMotionAllowed()
    val shift = remember { Animatable(0f) }
    LaunchedEffect(key) {
        if (!motion) return@LaunchedEffect
        shift.snapTo(0f)
        shift.animateTo(
            0f,
            keyframes {
                durationMillis = 360
                -12f at 72 using LinearEasing
                10f at 144 using LinearEasing
                -7f at 216 using LinearEasing
                4f at 288 using LinearEasing
            },
        )
    }
    return graphicsLayer { translationX = shift.value.dp.toPx() }
}

@Composable
fun Modifier.activeFlare(active: Boolean): Modifier {
    val accent = Theme.colors.accent
    val motion = rememberMotionAllowed()
    val level = remember { Animatable(if (active) FLARE_REST else 0f) }
    var was by remember { mutableStateOf(active) }
    LaunchedEffect(active) {
        val fresh = active && !was
        was = active
        if (fresh && motion) {
            level.animateTo(1f, tween(250))
            level.animateTo(FLARE_REST, tween(250))
        } else {
            level.snapTo(if (active) FLARE_REST else 0f)
        }
    }
    return drawWithContent {
        if (level.value > 0f) flareGlow(accent, level.value)
        drawContent()
        if (level.value > 0f) {
            drawRoundRect(accent, cornerRadius = CornerRadius(18.dp.toPx()), style = Stroke(1.5.dp.toPx()))
        }
    }
}

private fun DrawScope.flareGlow(color: Color, level: Float) {
    val step = 24.dp.toPx() * level / 6f
    repeat(6) {
        val spread = step * (it + 1)
        drawRoundRect(
            color.copy(alpha = 0.3f * level * (1f - it / 6f)),
            Offset(-spread, -spread),
            Size(size.width + spread * 2f, size.height + spread * 2f),
            CornerRadius(18.dp.toPx() + spread),
            Stroke(step + 1f),
        )
    }
}

@Composable
fun rememberKick(key: Any?, from: Float): State<Float> {
    val motion = rememberMotionAllowed()
    val offset = remember { Animatable(0f) }
    var last by remember { mutableStateOf(key) }
    LaunchedEffect(key) {
        val changed = last != null && key != null && key != last
        if (key != null) last = key
        if (changed && motion) {
            offset.snapTo(from)
            offset.animateTo(0f, tween(450, easing = SpringyEase))
        } else {
            offset.snapTo(0f)
        }
    }
    return offset.asState()
}
