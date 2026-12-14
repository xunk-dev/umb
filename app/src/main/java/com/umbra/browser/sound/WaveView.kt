package com.umbra.browser.sound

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
import com.umbra.browser.designsystem.theme.Theme

internal val HANDLE_WIDTH = 9.dp
private const val WAVE_FLOOR = 0.06f

internal fun DrawScope.drawWave(peaks: FloatArray, from: Float, to: Float, lit: Color, dim: Color) {
    if (peaks.isEmpty()) return
    val pitch = size.width / peaks.size
    val bar = pitch * 0.5f
    val mid = size.height / 2f
    peaks.forEachIndexed { index, peak ->
        val center = (index + 0.5f) / peaks.size
        val color = if (center in from..to) lit else dim
        val half = (maxOf(peak, WAVE_FLOOR) * size.height / 2f - bar / 2f).coerceAtLeast(0f)
        val x = index * pitch + pitch / 2f
        drawLine(color, Offset(x, mid - half), Offset(x, mid + half), bar, StrokeCap.Round)
    }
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
) {
    val handle = Theme.colors.textPrimary
    Canvas(modifier) {
        drawWave(peaks, from, to, lit, dim)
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
