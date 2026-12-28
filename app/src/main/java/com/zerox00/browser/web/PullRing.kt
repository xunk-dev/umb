package com.zerox00.browser.web

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private const val SHOWN_MS = 600L
private const val LIMIT_MS = 15000L
private const val TURN_MS = 900
private const val SWEEP = 290f

@Composable
internal fun PullRing(state: PullState, progress: LoadProgress, modifier: Modifier = Modifier) {
    LaunchedEffect(state.refreshing) {
        if (!state.refreshing) return@LaunchedEffect
        delay(SHOWN_MS)
        withTimeoutOrNull(LIMIT_MS) { snapshotFlow { progress.active }.first { !it } }
        state.refreshing = false
    }
    if (!state.refreshing && state.pull <= 0f) return
    val shown = if (state.refreshing) PullMath.ARMED else state.pull
    val turn = if (state.refreshing && rememberMotionAllowed()) spin() else shown * SWEEP
    val colors = Theme.colors
    Box(
        modifier
            .padding(top = 12.dp)
            .graphicsLayer {
                translationY = (shown - 1f) * 56.dp.toPx()
                alpha = shown.coerceAtMost(1f)
            }
            .size(44.dp)
            .background(colors.surfaceRaised, AppShape.Round),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(24.dp)) {
            val stroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            drawArc(colors.cardBorder, 0f, 360f, false, style = stroke)
            drawArc(colors.accentBright, turn - 90f, SWEEP * shown.coerceAtMost(1f), false, style = stroke)
        }
    }
}

@Composable
private fun spin(): Float {
    val angle by rememberInfiniteTransition(label = "pull").animateFloat(
        0f, 360f, infiniteRepeatable(tween(TURN_MS, easing = LinearEasing)), label = "turn",
    )
    return angle
}
