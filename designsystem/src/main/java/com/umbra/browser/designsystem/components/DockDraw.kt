package com.umbra.browser.designsystem.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.theme.Palette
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
    eye(Offset(x - 9.dp.toPx(), y), open, alpha, 6f)
    eye(Offset(x + 9.dp.toPx(), y), open, alpha, -6f)
}

private fun DrawScope.eye(center: Offset, open: Float, alpha: Float, tilt: Float) {
    val width = 3.8.dp.toPx()
    val height = 6.5.dp.toPx() * open
    glow(center, 14.dp.toPx(), Color.White, 0.5f * alpha * open)
    rotate(tilt, center) {
        drawOval(
            Color.White.copy(alpha = alpha),
            topLeft = Offset(center.x - width, center.y - height),
            size = Size(width * 2, height * 2),
        )
    }
}

private fun DrawScope.glow(center: Offset, radius: Float, color: Color, alpha: Float) {
    val colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f))
    drawCircle(Brush.radialGradient(colors, center, radius), radius, center)
}
