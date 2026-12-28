package com.zerox00.browser.lock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.Theme

private const val EMBLEM = 132f
private const val GLYPH = 24f
private const val SHUT = "M57 63v-7a9 9 0 0 1 18 0v7"
private const val OPEN = "M57 63v-9a9 9 0 0 1 18 -2"
const val POWER_PATH = "M12 3v9M7 6a8 8 0 1 0 10 0"
const val DELETE_PATH = "M9 6h11v12H9l-6-6zM12 9l5 6M17 9l-5 6"
const val CHECK_PATH = "M5 13l4 4L19 7"
const val NEXT_PATH = "M15 5l-7 7 7 7"

@Composable
fun LockEmblem(on: Boolean) {
    val colors = Theme.colors
    val idle = colors.textMuted.copy(alpha = 0.35f)
    val ring = if (on) colors.accentBright else idle
    val core = if (on) colors.accent else idle
    Canvas(Modifier.size(EMBLEM.dp)) {
        scale(size.width / EMBLEM, Offset.Zero) {
            val mid = Offset(EMBLEM / 2, EMBLEM / 2)
            drawCircle(ring, 62f, mid, style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 7f))))
            drawCircle(ring, 48f, mid, style = Stroke(2f))
            drawCircle(core, 36f, mid)
            padlock(colors.onAccent, if (on) SHUT else OPEN)
        }
    }
}

private fun DrawScope.padlock(ink: Color, shackle: String) {
    val line = Stroke(3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(ink, Offset(52f, 63f), Size(28f, 21f), CornerRadius(5f), style = line)
    drawPath(parse(shackle), ink, style = line)
}

private fun parse(data: String): Path = PathParser().parsePathString(data).toPath()

@Composable
fun LineGlyph(data: String, tint: Color, size: Int = 20, mirrored: Boolean = false) {
    val flip = mirrored && LocalLayoutDirection.current == LayoutDirection.Ltr
    Canvas(Modifier.size(size.dp)) {
        val unit = this.size.width / GLYPH
        scale(if (flip) -unit else unit, unit, Offset.Zero) {
            val shift = if (flip) -GLYPH else 0f
            val path = parse(data).apply { translate(Offset(shift, 0f)) }
            drawPath(path, tint, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
