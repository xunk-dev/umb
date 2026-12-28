package com.zerox00.browser.sound

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.rememberLoop
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.theme.Theme
import kotlin.math.abs

internal val HANDLE_WIDTH = 9.dp
private const val WAVE_FLOOR = 0.06f
private const val DANCE_MS = 520

internal fun DrawScope.drawWave(peaks: FloatArray, from: Float, to: Float, lit: Color, dim: Color, scale: (Int) -> Float = { 1f }) {
    if (peaks.isEmpty()) return
    val pitch = size.width / peaks.size
    val bar = pitch * 0.5f
    val mid = size.height / 2f
    peaks.forEachIndexed { index, peak ->
        val center = (index + 0.5f) / peaks.size
        val color = if (center in from..to) lit else dim
        val reach = maxOf(peak, WAVE_FLOOR) * scale(index) * size.height / 2f
        val half = (minOf(reach, size.height / 2f) - bar / 2f).coerceAtLeast(0f)
        val x = index * pitch + pitch / 2f
        drawLine(color, Offset(x, mid - half), Offset(x, mid + half), bar, StrokeCap.Round)
    }
}

internal fun DrawScope.drawCursor(fraction: Float, color: Color) {
    val x = size.width * fraction.coerceIn(0f, 1f)
    drawLine(color, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx(), StrokeCap.Round)
}

@Composable
fun WaveView(
    peaks: FloatArray,
    from: Float,
    to: Float,
    modifier: Modifier = Modifier,
    handles: Boolean = false,
    lit: Color = Theme.colors.accentBright,
    dim: Color = lit.copy(alpha = 0.26f),
    cursor: Float? = null,
    dance: Boolean = false,
) {
    val handle = Theme.colors.textPrimary
    val running = dance && rememberMotionAllowed()
    val phase = rememberLoop(running, DANCE_MS)
    Canvas(modifier) {
        drawWave(peaks, from, to, lit, dim) { if (running) danceScale(it, phase.value) else 1f }
        cursor?.let { drawCursor(it, handle) }
        if (handles) {
            drawHandle(from, handle)
            drawHandle(to, handle)
        }
    }
}

private fun DrawScope.drawHandle(fraction: Float, color: Color) {
    val width = HANDLE_WIDTH.toPx()
    val x = (size.width * fraction).coerceIn(width / 2f, size.width - width / 2f)
    drawRoundRect(color, Offset(x - width / 2f, 0f), Size(width, size.height), CornerRadius(2.dp.toPx()))
}

private fun danceScale(index: Int, phase: Float): Float {
    val shifted = (phase + (index * 47 % 200) / DANCE_MS.toFloat()) % 1f
    return 0.2f + 1.1f * (1f - abs(2f * shifted - 1f))
}
