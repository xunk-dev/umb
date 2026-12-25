package com.zerox00.browser.designsystem.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class DeviceArtKind { LAPTOP, DESKTOP, MAC, LINUX, PHONE, RANDOM }

@Composable
fun DeviceArt(
    kind: DeviceArtKind,
    tint: Color,
    modifier: Modifier = Modifier,
    width: Dp = 56.dp,
    animate: Boolean = false,
) {
    if (animate) {
        MotionBox(modifier) { running -> BobbingArt(kind, tint, width, running) }
    } else {
        ArtCanvas(kind, tint, width, modifier)
    }
}

@Composable
private fun BobbingArt(kind: DeviceArtKind, tint: Color, width: Dp, running: Boolean) {
    val phase = rememberLoop(running, millis = 1750, easing = FastOutSlowInEasing, reverse = true)
    ArtCanvas(kind, tint, width, Modifier.graphicsLayer { translationY = -6.dp.toPx() * phase.value })
}

@Composable
private fun ArtCanvas(kind: DeviceArtKind, tint: Color, width: Dp, modifier: Modifier) {
    Canvas(modifier.size(width, width * 0.625f)) { drawDevice(kind, tint) }
}

private fun DrawScope.drawDevice(kind: DeviceArtKind, tint: Color) {
    when (kind) {
        DeviceArtKind.LAPTOP -> {
            body(12f, 4f, 40f, 26f, 3f, tint)
            line(tint, false, 4f, 35f, 60f, 35f)
        }
        DeviceArtKind.DESKTOP -> {
            body(8f, 3f, 36f, 25f, 3f, tint)
            line(tint, false, 26f, 28f, 26f, 35f)
            line(tint, false, 17f, 36f, 35f, 36f)
            outline(49f, 8f, 10f, 28f, 2f, tint)
        }
        DeviceArtKind.MAC -> {
            body(12f, 4f, 40f, 27f, 4f, tint)
            line(tint, true, 27f, 5f, 37f, 5f, 37f, 8f, 27f, 8f)
            line(tint, false, 6f, 35f, 58f, 35f)
        }
        DeviceArtKind.LINUX -> {
            body(10f, 4f, 44f, 32f, 4f, tint)
            line(tint, false, 18f, 14f, 25f, 20f, 18f, 26f)
            line(tint, false, 29f, 28f, 41f, 28f)
        }
        DeviceArtKind.PHONE -> {
            body(21f, 2f, 22f, 36f, 5f, tint)
            line(tint, false, 29f, 33f, 35f, 33f)
        }
        DeviceArtKind.RANDOM -> drawDice(tint)
    }
}

private fun DrawScope.drawDice(tint: Color) {
    body(17f, 5f, 30f, 30f, 7f, tint)
    val k = size.width / 64f
    listOf(25f to 13f, 39f to 13f, 32f to 20f, 25f to 27f, 39f to 27f).forEach { (x, y) ->
        drawCircle(tint, radius = 2f * k, center = Offset(x * k, y * k))
    }
}

private fun DrawScope.body(x: Float, y: Float, w: Float, h: Float, r: Float, tint: Color) {
    val k = size.width / 64f
    drawRoundRect(tint.copy(alpha = 0.25f), Offset(x * k, y * k), Size(w * k, h * k), CornerRadius(r * k))
    outline(x, y, w, h, r, tint)
}

private fun DrawScope.outline(x: Float, y: Float, w: Float, h: Float, r: Float, tint: Color) {
    val k = size.width / 64f
    drawRoundRect(tint, Offset(x * k, y * k), Size(w * k, h * k), CornerRadius(r * k), style = stroke(k))
}

private fun DrawScope.line(tint: Color, closed: Boolean, vararg v: Float) {
    val k = size.width / 64f
    val path = Path()
    for (i in 0 until v.size / 2) {
        if (i == 0) path.moveTo(v[0] * k, v[1] * k) else path.lineTo(v[2 * i] * k, v[2 * i + 1] * k)
    }
    if (closed) path.close()
    drawPath(path, tint, style = stroke(k))
}

private fun stroke(k: Float) = Stroke(2f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
