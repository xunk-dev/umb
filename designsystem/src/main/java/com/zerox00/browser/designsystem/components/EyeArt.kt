package com.zerox00.browser.designsystem.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.zerox00.browser.designsystem.theme.Palette
import kotlin.math.atan2
import kotlin.math.sqrt

const val MASCOT_ART = 640f
const val EYES_CENTER_X = 398.75f
const val EYES_CENTER_Y = 277.5f
const val LEFT_EYE_X = 360.5f
const val RIGHT_EYE_X = 437f

private const val LEFT_RADIUS = 22.5f
private const val RIGHT_RADIUS = 20f
private const val EYE_RADIUS_Y = 32.5f
private const val GLOW_REACH = 1.9f
private const val WIDEN = 0.08f

class EyePose(
    val lid: Float = 1f,
    val alert: Float = 0f,
    val look: Offset = Offset.Zero,
    val ambient: Float = 1f,
)

private fun cutPoint(calmX: Float, calmY: Float, sharpX: Float, sharpY: Float, alert: Float): Offset {
    val x = calmX + (sharpX - calmX) * alert
    val y = calmY + (sharpY - calmY) * alert
    val length = sqrt(x * x + y * y)
    return Offset(x / length, y / length)
}

private fun degrees(point: Offset): Float = Math.toDegrees(atan2(point.y, point.x).toDouble()).toFloat()

private fun eyePath(radius: Float, alert: Float): Path {
    val outer = cutPoint(-0.36f, -0.933f, -0.52f, -0.854f, alert)
    val inner = cutPoint(0.6f, -0.8f, 0.86f, -0.51f, alert)
    val start = degrees(inner)
    val sweep = (degrees(outer) - start + 360f) % 360f
    return Path().apply {
        moveTo(outer.x * radius, outer.y * EYE_RADIUS_Y)
        lineTo(inner.x * radius, inner.y * EYE_RADIUS_Y)
        arcTo(Rect(-radius, -EYE_RADIUS_Y, radius, EYE_RADIUS_Y), start, sweep, false)
        close()
    }
}

private fun DrawScope.softOval(center: Offset, radiusX: Float, radiusY: Float, color: Color) {
    val brush = Brush.radialGradient(listOf(color, Color.Transparent), center, radiusX)
    scale(1f, radiusY / radiusX, center) { drawCircle(brush, radiusX, center) }
}

fun DrawScope.mascotEye(left: Boolean, lid: Float, alert: Float, alpha: Float = 1f) {
    val radius = if (left) LEFT_RADIUS else RIGHT_RADIUS
    val open = lid.coerceIn(0.04f, 1f)
    val path = eyePath(radius, alert.coerceIn(0f, 1f))
    val widen = 1f + WIDEN * (1f - open)
    scale((if (left) 1f else -1f) * widen, open, Offset.Zero) {
        val halo = Palette.EyeHalo.copy(alpha = Palette.EyeHalo.alpha * alpha)
        softOval(Offset.Zero, radius * GLOW_REACH, EYE_RADIUS_Y * GLOW_REACH, halo)
        val fill = Brush.verticalGradient(
            listOf(Palette.White, Palette.EyeShade),
            startY = -EYE_RADIUS_Y,
            endY = EYE_RADIUS_Y,
        )
        drawPath(path, fill, alpha = alpha)
    }
}

fun DrawScope.mascotEyes(pose: EyePose) {
    val unit = size.minDimension / MASCOT_ART
    val origin = Size(MASCOT_ART * unit, MASCOT_ART * unit)
    translate((size.width - origin.width) / 2f, (size.height - origin.height) / 2f) {
        scale(unit, unit, Offset.Zero) {
            val face = Palette.EyeAmbient.copy(alpha = Palette.EyeAmbient.alpha * pose.ambient * pose.lid)
            softOval(Offset(EYES_CENTER_X, EYES_CENTER_Y + 3f), 130f, 92f, face)
            listOf(LEFT_EYE_X to true, RIGHT_EYE_X to false).forEach { (x, left) ->
                translate(x + pose.look.x, EYES_CENTER_Y + pose.look.y) { mascotEye(left, pose.lid, pose.alert) }
            }
        }
    }
}
