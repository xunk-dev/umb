package com.zerox00.browser.designsystem.icons

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke

internal class IconPath(private val s: Float) {
    val path = Path()

    fun m(x: Float, y: Float) = path.moveTo(x * s, y * s)

    fun l(x: Float, y: Float) = path.lineTo(x * s, y * s)

    fun a(cx: Float, cy: Float, r: Float, start: Float, sweep: Float) =
        path.arcTo(Rect((cx - r) * s, (cy - r) * s, (cx + r) * s, (cy + r) * s), start, sweep, false)

    fun z() = path.close()
}

internal fun DrawScope.poly(color: Color, stroke: Stroke, close: Boolean, vararg v: Float) {
    val s = size.minDimension
    val path = Path()
    for (i in 0 until v.size / 2) {
        if (i == 0) path.moveTo(v[0] * s, v[1] * s) else path.lineTo(v[2 * i] * s, v[2 * i + 1] * s)
    }
    if (close) path.close()
    drawPath(path, color, style = stroke)
}

internal fun DrawScope.box(color: Color, stroke: Stroke, x: Float, y: Float, w: Float, h: Float, r: Float) {
    val s = size.minDimension
    drawRoundRect(color, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(r * s), stroke)
}

internal fun DrawScope.ring(color: Color, stroke: Stroke, cx: Float, cy: Float, r: Float) {
    val s = size.minDimension
    drawCircle(color, radius = r * s, center = Offset(cx * s, cy * s), style = stroke)
}

internal fun DrawScope.dot(color: Color, cx: Float, cy: Float, r: Float) {
    val s = size.minDimension
    drawCircle(color, radius = r * s, center = Offset(cx * s, cy * s), style = Fill)
}

internal fun DrawScope.arc(color: Color, stroke: Stroke, cx: Float, cy: Float, rx: Float, ry: Float, start: Float, sweep: Float) {
    val s = size.minDimension
    drawArc(color, start, sweep, false, Offset((cx - rx) * s, (cy - ry) * s), Size(rx * 2 * s, ry * 2 * s), style = stroke)
}

internal fun DrawScope.shape(color: Color, stroke: Stroke, fill: Boolean, build: IconPath.() -> Unit) {
    val built = IconPath(size.minDimension).apply(build)
    drawPath(built.path, color, style = if (fill) Fill else stroke)
}
