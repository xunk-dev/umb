package com.zerox00.browser

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.SmoothEase
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.theme.Palette
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private const val DROP_MS = 340
private const val LIFT_MS = 220
private const val FOCUS_WAIT_MS = 400L

internal class CapsuleState(startPresent: Boolean) {
    val progress = Animatable(0f)
    var present by mutableStateOf(startPresent)

    val drop: Float get() = (progress.value / 0.5f).coerceIn(0f, 1f)
    val grow: Float get() = ((progress.value - 0.25f) / 0.75f).coerceIn(0f, 1f)
    val reveal: Float get() = ((progress.value - 0.55f) / 0.45f).coerceIn(0f, 1f)
}

@Composable
internal fun rememberCapsuleState(visible: Boolean): CapsuleState {
    val state = remember { CapsuleState(visible) }
    val motion by rememberUpdatedState(rememberMotionAllowed())
    val window = LocalWindowInfo.current
    LaunchedEffect(visible) {
        if (visible) {
            state.present = true
            withTimeoutOrNull(FOCUS_WAIT_MS) { snapshotFlow { window.isWindowFocused }.first { it } }
            repeat(2) { withFrameNanos { } }
            if (motion) state.progress.animateTo(1f, tween(DROP_MS, easing = LinearEasing)) else state.progress.snapTo(1f)
        } else {
            if (motion) state.progress.animateTo(0f, tween(LIFT_MS, easing = LinearEasing)) else state.progress.snapTo(0f)
            state.present = false
        }
    }
    return state
}

private fun capsuleRect(size: Size, grow: Float, density: Density): Rect = with(density) {
    val t = SmoothEase.transform(grow)
    val small = Size(minOf(76.dp.toPx(), size.width), minOf(30.dp.toPx(), size.height))
    val width = small.width + (size.width - small.width) * t
    val height = small.height + (size.height - small.height) * t
    Rect(Offset((size.width - width) / 2f, (size.height - height) / 2f), Size(width, height))
}

private fun capsuleRound(rect: Rect, density: Density): CornerRadius {
    val radius = minOf(rect.height / 2f, with(density) { 30.dp.toPx() })
    return CornerRadius(radius, radius)
}

private class CapsuleShape(private val grow: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val rect = capsuleRect(size, grow, density)
        return Outline.Rounded(RoundRect(rect, capsuleRound(rect, density)))
    }
}

internal fun Modifier.capsuleDrop(state: CapsuleState, fill: Color, rim: Color): Modifier =
    graphicsLayer {
        val t = SmoothEase.transform(state.drop)
        translationY = -(1f - t) * (size.height + 24.dp.toPx())
        alpha = (state.progress.value * 4f).coerceIn(0f, 1f)
    }
        .drawBehind {
            val rect = capsuleRect(size, state.grow, this)
            val round = capsuleRound(rect, this)
            val flash = sin(state.grow * PI).toFloat().coerceAtLeast(0f)
            drawRoundRect(fill, rect.topLeft, rect.size, round)
            drawRoundRect(
                lerp(rim.copy(alpha = 0.5f), Palette.DockRim, flash),
                rect.topLeft, rect.size, round, Stroke((1f + flash).dp.toPx()),
            )
        }
        .graphicsLayer {
            clip = true
            shape = CapsuleShape(state.grow)
        }

internal fun Modifier.capsuleRise(progress: () -> Float): Modifier = graphicsLayer {
    translationY = (1f - progress()) * size.height
}

@Composable
internal fun rememberRise(animate: Boolean, millis: Int): () -> Float {
    val rise = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(millis, easing = FastOutSlowInEasing)) }
    return { rise.value }
}
