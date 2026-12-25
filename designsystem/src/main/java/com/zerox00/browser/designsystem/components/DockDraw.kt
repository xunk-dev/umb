package com.zerox00.browser.designsystem.components

import kotlin.math.abs
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.Palette
import kotlin.math.PI
import kotlin.math.sin

private const val EDGE = 54f
private const val CONTROL = 18f
private const val ICON_Y = 74f

internal fun DrawScope.dockBody(glowX: Float) {
    val edge = EDGE.dp.toPx()
    val rim = Path().apply {
        moveTo(0f, edge)
        quadraticTo(size.width / 2, CONTROL.dp.toPx(), size.width, edge)
    }
    val body = Path().apply {
        addPath(rim)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(body, Palette.DockFill)
    val glowCenter = Offset(glowX, 56.dp.toPx())
    scale(1.8f, 1f, glowCenter) { glow(glowCenter, 40.dp.toPx(), Palette.DockGlow, 0.6f) }
    val span = 150.dp.toPx()
    val light = Brush.horizontalGradient(
        listOf(Palette.DockRimEdge, Palette.DockRim, Palette.DockRimEdge),
        startX = glowX - span,
        endX = glowX + span,
    )
    drawPath(rim, light, style = Stroke(1.5.dp.toPx()))
}

internal fun DrawScope.dockIcon(item: DockItem, x: Float, color: Color) {
    val unit = 28.dp.toPx() / 24f
    val line = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    translate(x - 12f * unit, ICON_Y.dp.toPx() - 12f * unit) {
        scale(unit, unit, Offset.Zero) {
            drawPath(item.path, color, style = line)
            item.dot?.let { dot ->
                val style = if (dot.filled) Fill else line
                drawCircle(color, dot.radius, Offset(dot.x, dot.y), style = style)
            }
        }
    }
}

internal fun DrawScope.shadowEyes(x: Float, progress: Float) {
    if (progress >= 1f) return
    val alpha = (sin(progress * PI).toFloat() * 1.6f).coerceIn(0f, 1f)
    val blinking = progress > 0.6f && progress < 0.7f
    val open = if (blinking) 0.1f else (progress * 5f).coerceIn(0f, 1f)
    val t = x / size.width
    val y = (EDGE - 2f * (EDGE - CONTROL) * t * (1f - t) - 19f).dp.toPx()
    eye(Offset(x - 9.dp.toPx(), y), open, alpha, -1f)
    eye(Offset(x + 9.dp.toPx(), y), open, alpha, 1f)
}

internal fun DrawScope.shadowBody(tail: Float, head: Float) {
    val stretch = abs(head - tail)
    if (stretch < 2.dp.toPx()) return
    fun rim(x: Float): Offset {
        val t = x / size.width
        return Offset(x, (EDGE - 2f * (EDGE - CONTROL) * t * (1f - t) - 16f).dp.toPx())
    }
    val thin = 1f / (1f + stretch / 140.dp.toPx())
    repeat(25) {
        val u = it / 24f
        val radius = (8f + 7f * u * u) * (0.6f + 0.4f * thin)
        drawCircle(Color(0xFF030203), radius.dp.toPx(), rim(tail + (head - tail) * u))
    }
}

private fun DrawScope.eye(center: Offset, open: Float, alpha: Float, side: Float) {
    glow(center, 14.dp.toPx(), Color.White, 0.5f * alpha * open)
    drawPath(guardEye(center, 7.dp.toPx(), 4.3.dp.toPx() * open, side), Color.White.copy(alpha = alpha))
}

private fun DrawScope.glow(center: Offset, radius: Float, color: Color, alpha: Float) {
    val colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f))
    drawCircle(Brush.radialGradient(colors, center, radius), radius, center)
}

internal fun DrawScope.dockGlow(x: Float, strength: Float) {
    val center = Offset(x, ICON_Y.dp.toPx())
    val radius = 26.dp.toPx()
    val colors = listOf(Palette.EmberDot.copy(alpha = 0.6f * strength), Color.Transparent)
    drawCircle(Brush.radialGradient(colors, center, radius), radius, center)
}
