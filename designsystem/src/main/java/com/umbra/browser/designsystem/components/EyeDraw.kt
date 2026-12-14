package com.umbra.browser.designsystem.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.theme.Palette
import kotlin.math.cos
import kotlin.math.sin

internal class EyeFrame(val open: Float, val gx: Float, val gy: Float, val blink: Float, val pupil: Float)

internal class EyePaint(val accent: Color, val bright: Color, val rim: Color, val rimLit: Color)

private const val GazeX = 0.0786f
private const val GazeY = 0.066f
private const val LidReach = 0.816f
private const val LidCurve = 0.7368f

private val Lashes = listOf(
    floatArrayOf(21.4f, 41.8f, 17f, 47.5f),
    floatArrayOf(38f, 44.8f, 34.5f, 51.5f),
    floatArrayOf(54f, 46.4f, 52f, 53.5f),
    floatArrayOf(70f, 47f, 70f, 54.5f),
    floatArrayOf(86f, 46.4f, 88f, 53.5f),
    floatArrayOf(102f, 44.8f, 105.5f, 51.5f),
    floatArrayOf(118.6f, 41.8f, 123f, 47.5f),
)

internal fun almondUpper(s: Size): Path = Path().apply {
    moveTo(0.0143f * s.width, 0.5f * s.height)
    cubicTo(0.2143f * s.width, 0.0789f * s.height, 0.7857f * s.width, 0.0789f * s.height, 0.9857f * s.width, 0.5f * s.height)
}

internal fun almond(s: Size): Path = almondUpper(s).apply {
    cubicTo(0.7857f * s.width, 0.9211f * s.height, 0.2143f * s.width, 0.9211f * s.height, 0.0143f * s.width, 0.5f * s.height)
    close()
}

private fun DrawScope.irisCenter(f: EyeFrame, scale: Float = 1f) =
    Offset(size.width * (0.5f + f.gx * GazeX * scale), size.height * (0.5f + f.gy * GazeY * scale))

internal fun DrawScope.drawEye(f: EyeFrame, p: EyePaint) {
    val o = f.open.coerceIn(0f, 1f)
    val shape = almond(size)
    if (o > 0.02f) drawHalo(o, p)
    clipPath(shape) {
        drawVoid(o, f, p)
        if (o > 0.02f) {
            drawIris(f, p)
            drawHighlights(f, o)
        }
        drawShade()
        drawLids(f.open * (1f - f.blink))
    }
    drawRim(o, shape, p)
    drawLashes(o)
}

private fun DrawScope.drawHalo(o: Float, p: EyePaint) {
    val radius = size.width * 0.62f
    val brush = Brush.radialGradient(listOf(p.accent.copy(alpha = 0.38f * o), Color.Transparent), center, radius)
    drawCircle(brush, radius, center)
}

private fun DrawScope.drawVoid(o: Float, f: EyeFrame, p: EyePaint) {
    drawRect(Brush.radialGradient(listOf(Palette.EyeVoid, Palette.EyeVoidEdge), center, size.width * 0.5f))
    if (o <= 0f) return
    val c = irisCenter(f)
    val radius = size.width * 0.4f
    drawCircle(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.55f * o), Color.Transparent), c, radius), radius, c)
}

private fun DrawScope.drawIris(f: EyeFrame, p: EyePaint) {
    val c = irisCenter(f)
    val r = size.width * 0.186f
    val body = Brush.radialGradient(
        0f to Palette.IrisPale, 0.34f to p.bright, 0.58f to p.accent, 0.82f to Palette.CrimsonDeep, 1f to Palette.EyeVoidEdge,
        center = c, radius = r,
    )
    drawCircle(body, r, c)
    drawFibers(c, r)
    drawCircle(Brush.radialGradient(0.7f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.6f), center = c, radius = r), r, c)
    drawCircle(Color.Black.copy(alpha = 0.85f), r, c, style = Stroke(r * 0.09f))
    drawCircle(Color.Black.copy(alpha = 0.45f), r * 0.4f * f.pupil, c)
    drawCircle(Color.Black, r * 0.31f * f.pupil, c)
}

private fun DrawScope.drawFibers(c: Offset, r: Float) {
    val count = 40
    repeat(count) { i ->
        val a = (i * 2 * Math.PI / count).toFloat()
        val dx = cos(a)
        val dy = sin(a)
        val tone = if (i % 2 == 0) Color.Black.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.14f)
        drawLine(tone, Offset(c.x + dx * r * 0.36f, c.y + dy * r * 0.36f), Offset(c.x + dx * r * 0.9f, c.y + dy * r * 0.9f), r * 0.06f)
    }
}

private fun DrawScope.drawHighlights(f: EyeFrame, o: Float) {
    val c = irisCenter(f, 0.45f)
    val w = size.width
    val h = size.height
    val big = Offset(c.x - w * 0.089f, c.y - h * 0.178f)
    rotate(-25f, big) {
        drawOval(Color.White.copy(alpha = 0.92f * o), Offset(big.x - w * 0.039f, big.y - h * 0.046f), Size(w * 0.079f, h * 0.092f))
    }
    drawCircle(Color.White.copy(alpha = 0.55f * o), w * 0.014f, Offset(c.x + w * 0.093f, c.y + h * 0.145f))
}

private fun DrawScope.drawShade() {
    drawRect(Brush.radialGradient(0.52f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f), center = center, radius = size.width * 0.5f))
    drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.65f), 0.38f to Color.Transparent))
    drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.15f), 0.5f to Color.Transparent))
}

private fun DrawScope.lidPath(top: Boolean): Path {
    val w = size.width
    val h = size.height
    val far = if (top) -0.9f * h else 1.9f * h
    return Path().apply {
        if (top) {
            moveTo(-0.03f * w, far)
            lineTo(1.03f * w, far)
            lineTo(1.03f * w, 0.5f * h)
            quadraticTo(0.5f * w, LidCurve * h, -0.03f * w, 0.5f * h)
        } else {
            moveTo(-0.03f * w, 0.5f * h)
            quadraticTo(0.5f * w, LidCurve * h, 1.03f * w, 0.5f * h)
            lineTo(1.03f * w, far)
            lineTo(-0.03f * w, far)
        }
        close()
    }
}

private fun DrawScope.drawLids(open: Float) {
    val h = size.height
    val shift = open * h * LidReach
    val topFill = Brush.verticalGradient(0f to Palette.LidHigh, 0.6f to Palette.LidMid, 1f to Palette.LidLow, startY = -0.9f * h, endY = LidCurve * h)
    val bottomFill = Brush.verticalGradient(listOf(Palette.LidMid, Palette.LidLow), startY = 0.5f * h, endY = 1.9f * h)
    translate(top = -shift) { drawPath(lidPath(true), topFill) }
    translate(top = shift) { drawPath(lidPath(false), bottomFill) }
    translate(top = -shift) { drawPath(lidEdge(), Color.White.copy(alpha = 0.19f), style = Stroke(1.2.dp.toPx())) }
    translate(top = shift) { drawPath(lidEdge(), Color.Black, style = Stroke(1.5.dp.toPx())) }
}

private fun DrawScope.lidEdge(): Path = Path().apply {
    moveTo(-0.03f * size.width, 0.5f * size.height)
    quadraticTo(0.5f * size.width, LidCurve * size.height, 1.03f * size.width, 0.5f * size.height)
}

private fun DrawScope.drawRim(o: Float, shape: Path, p: EyePaint) {
    if (o > 0.02f) drawPath(shape, p.accent.copy(alpha = 0.35f * o), style = Stroke(3.dp.toPx()))
    drawPath(shape, lerp(p.rim, p.rimLit, o), style = Stroke(1.2.dp.toPx()))
    if (o > 0.02f) drawPath(almondUpper(size), Palette.IrisPale.copy(alpha = 0.85f * o), style = Stroke(1.dp.toPx()))
}

private fun DrawScope.drawLashes(o: Float) {
    val alpha = (1f - o * 3f).coerceIn(0f, 1f)
    if (alpha <= 0f) return
    val sx = size.width / 140f
    val sy = size.height / 76f
    Lashes.forEach { l ->
        drawLine(Palette.EyeLash.copy(alpha = alpha), Offset(l[0] * sx, l[1] * sy), Offset(l[2] * sx, l[3] * sy), 1.2.dp.toPx(), StrokeCap.Round)
    }
}
