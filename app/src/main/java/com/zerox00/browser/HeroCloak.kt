package com.zerox00.browser

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.zerox00.browser.designsystem.theme.Palette

private const val ART_WIDTH = 1080f
private const val ART_TOP = 95f
private const val SHARP = 8f
private const val SOFT = 22f
private const val PASS_ALPHA = 0.3f
private const val FACE_X = 0.054f
private const val FACE_Y = 0.685f
private val SPREADS = floatArrayOf(2.4f, 1.2f, 0f, -1f)

private class Art(val width: Float, val unit: Float) {
    fun px(value: Float): Float = value * unit / ART_WIDTH

    fun x(value: Float): Float = width / 2f + px(value - ART_WIDTH / 2f)

    fun y(value: Float): Float = px(value - ART_TOP)
}

private class Fold(val path: Path, val width: Float, val blur: Float, val color: Color, val alpha: Float)

private fun Art.leftShoulder(): Path {
    val join = x(262f)
    return Path().apply {
        moveTo(0f, y(1215f))
        cubicTo(join * 0.305f, y(1192f), join - px(73f), y(1140f), join, y(1085f))
    }
}

private fun Art.rightShoulder(): Path {
    val join = x(835f)
    return Path().apply {
        moveTo(join, y(1095f))
        cubicTo(join + px(73f), y(1150f), width - (width - join) * 0.327f, y(1188f), width, y(1196f))
    }
}

private fun Art.body(height: Float): Path {
    val right = x(835f)
    return leftShoulder().apply {
        lineTo(x(319f), y(1075f))
        lineTo(x(778f), y(1075f))
        lineTo(right, y(1095f))
        cubicTo(right + px(73f), y(1150f), width - (width - right) * 0.327f, y(1188f), width, y(1196f))
        lineTo(width, height)
        lineTo(0f, height)
        close()
    }
}

private fun Art.curve(vararg p: Float): Path = Path().apply {
    moveTo(x(p[0]), y(p[1]))
    cubicTo(x(p[2]), y(p[3]), x(p[4]), y(p[5]), x(p[6]), y(p[7]))
}

private fun Art.fold(path: Path, width: Float, blur: Float, color: Color, alpha: Float) =
    Fold(path, px(width), px(blur), color, alpha)

private fun Art.folds(): List<Fold> = listOf(
    fold(curve(330f, 1040f, 270f, 1130f, 170f, 1200f, -20f, 1290f), 46f, SOFT, Palette.CloakShade, 0.75f),
    fold(curve(330f, 1020f, 262f, 1112f, 160f, 1178f, -20f, 1252f), 9f, SHARP, Palette.CloakFold, 0.55f),
    fold(curve(760f, 1040f, 830f, 1130f, 920f, 1210f, 1100f, 1290f), 48f, SOFT, Palette.CloakShade, 0.75f),
    fold(curve(772f, 1025f, 848f, 1112f, 940f, 1180f, 1100f, 1240f), 9f, SHARP, Palette.CloakFold, 0.45f),
    fold(curve(430f, 1100f, 400f, 1170f, 330f, 1240f, 180f, 1330f), 34f, SOFT, Palette.CloakShade, 0.6f),
    fold(curve(660f, 1100f, 700f, 1180f, 790f, 1250f, 930f, 1340f), 34f, SOFT, Palette.CloakShade, 0.6f),
    fold(curve(150f, 1175f, 90f, 1240f, 40f, 1330f, -10f, 1470f), 30f, SOFT, Palette.CloakRimGlow, 0.2f),
)

private fun DrawScope.softStroke(path: Path, width: Float, blur: Float, color: Color, alpha: Float) {
    SPREADS.forEach { spread ->
        val stroke = Stroke((width + blur * spread).coerceAtLeast(1f), cap = StrokeCap.Round)
        drawPath(path, color, alpha = alpha * PASS_ALPHA, style = stroke)
    }
}

@Composable
fun HeroCloak(unit: Dp, modifier: Modifier = Modifier) {
    val unitPx = with(LocalDensity.current) { unit.toPx() }
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleY = 1f - 0.004f * Life.breath()
            }
            .bodyReveal({ unitPx }) { box -> Offset(box.width / 2f + unitPx * FACE_X, unitPx * FACE_Y) }
            .drawWithCache {
                val art = Art(size.width, unit.toPx())
                val body = art.body(size.height)
                val left = art.leftShoulder()
                val right = art.rightShoulder()
                val folds = art.folds()
                val fill = Brush.verticalGradient(
                    0f to Palette.CloakTop, 0.3f to Palette.CloakMid, 1f to Palette.CloakLow,
                    startY = art.y(1040f), endY = art.y(1900f),
                )
                val rim = Brush.horizontalGradient(
                    listOf(Palette.CloakRim.copy(alpha = 0.15f), Palette.CloakRim),
                    startX = 0f, endX = art.x(330f),
                )
                onDrawBehind {
                    drawPath(body, fill)
                    clipPath(body) {
                        folds.forEach { softStroke(it.path, it.width, it.blur, it.color, it.alpha) }
                    }
                    softStroke(left, art.px(20f), art.px(SOFT), Palette.CloakRimGlow, 0.55f)
                    drawPath(left, rim, style = Stroke(art.px(4f)))
                    drawPath(right, Palette.CloakRimCold, style = Stroke(art.px(3f)))
                }
            },
    )
}
