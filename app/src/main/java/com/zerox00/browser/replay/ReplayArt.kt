package com.zerox00.browser.replay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.theme.Palette

private val Taps = listOf(Offset(-45f, -48f), Offset(60f, 12f), Offset(0f, 79f))

@Composable
internal fun ReplayArt(requests: Boolean, label: String, modifier: Modifier = Modifier) {
    val motion = rememberMotionAllowed()
    val enter = remember(requests) { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(requests, motion) { enter.animateTo(1f, tween(500)) }
    val phase = if (motion) {
        rememberInfiniteTransition(label = "replay").animateFloat(
            0f, 1f, infiniteRepeatable(tween(2700, easing = LinearEasing), RepeatMode.Restart), label = "phase",
        )
    } else {
        null
    }
    val text = rememberTextMeasurer()
    Canvas(modifier.aspectRatio(390f / 320f).semantics { contentDescription = label }) {
        val unit = size.width / 390f
        scale(unit, unit, Offset.Zero) {
            translate(0f, -30f + (1f - enter.value) * 24f) {
                page()
                if (requests) flows(phase?.value) else taps(phase?.value, enter.value, text)
            }
        }
    }
}

private fun iso(x: Float, y: Float) = Offset(195f + (x - y) * .866f, 250f + (x + y) * .5f - 18f)

private fun DrawScope.plan(cx: Float, cy: Float, draw: DrawScope.() -> Unit) {
    val matrix = Matrix().apply {
        values[Matrix.ScaleX] = .866f
        values[Matrix.SkewY] = .5f
        values[Matrix.SkewX] = -.866f
        values[Matrix.ScaleY] = .5f
        values[Matrix.TranslateX] = cx
        values[Matrix.TranslateY] = cy
    }
    withTransform({ transform(matrix) }, draw)
}

private fun DrawScope.block(x: Float, y: Float, w: Float, h: Float, r: Float, brush: Brush) =
    drawRoundRect(brush, Offset(x, y), Size(w, h), CornerRadius(r))

private fun DrawScope.slab(cx: Float, cy: Float, half: Size, r: Float, depth: Int, rim: Color) {
    val at = Offset(-half.width, -half.height)
    for (z in 0 until depth) plan(cx, cy - z) { block(at.x, at.y, half.width * 2, half.height * 2, r, SolidColor(Palette.Dusk)) }
    plan(cx, cy - depth) {
        block(at.x, at.y, half.width * 2, half.height * 2, r, Brush.linearGradient(listOf(Palette.Slate, Palette.Soot), at, -at))
        drawRoundRect(rim, at, Size(half.width * 2, half.height * 2), CornerRadius(r), style = Stroke(1.5f))
    }
}

private fun DrawScope.page() {
    val glow = Offset(195f, 250f)
    drawCircle(Brush.radialGradient(listOf(Palette.Crimson.copy(alpha = .4f), Color.Transparent), glow, 190f), 190f, glow)
    slab(195f, 250f, Size(80f, 105f), 28f, 18, Palette.Fog)
    plan(195f, 232f) {
        val ink = SolidColor(Palette.Ink)
        block(-62f, -90f, 124f, 16f, 8f, ink)
        block(-62f, -62f, 124f, 42f, 10f, Brush.linearGradient(listOf(Palette.Ember, Palette.CrimsonDeep), Offset(-62f, -62f), Offset(62f, -20f)))
        block(-62f, -6f, 124f, 22f, 7f, ink)
        block(-62f, 28f, 124f, 22f, 7f, ink)
        block(-48f, 66f, 96f, 26f, 13f, SolidColor(Palette.Snow))
    }
}

private fun DrawScope.taps(phase: Float?, enter: Float, text: TextMeasurer) {
    val points = Taps.map { iso(it.x, it.y) }
    val rise = Offset(0f, -58f - (1f - enter) * 32f)
    val route = Path().apply {
        points.forEachIndexed { i, p -> (p + rise).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
    }
    drawPath(route, Palette.EmberLine, style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f))))
    points.forEachIndexed { i, p ->
        plan(p.x, p.y) { drawCircle(Palette.Ember, 17f, Offset.Zero, style = Stroke(3f)) }
        val top = p + rise
        drawLine(Palette.Ember, top, p, 2f)
        drawCircle(Brush.linearGradient(listOf(Palette.Ember, Palette.CrimsonDeep), top - Offset(17f, 17f), top + Offset(17f, 17f)), 17f, top)
        drawCircle(Palette.White, 17f, top, style = Stroke(2f))
        val number = text.measure("${i + 1}", TextStyle(color = Palette.White, fontSize = (15f / (density * fontScale)).sp, fontWeight = FontWeight.Bold))
        drawText(number, topLeft = top - Offset(number.size.width / 2f, number.size.height / 2f))
    }
    if (phase != null) {
        val step = (phase * 3f).toInt().coerceAtMost(2)
        val local = phase * 3f - step
        val from = points[step]
        val to = points[(step + 1) % 3]
        val at = from + (to - from) * ((local - .4f) / .6f).coerceIn(0f, 1f)
        drawCircle(Palette.White.copy(alpha = .9f), 12f, at)
        if (local < .4f) drawCircle(Palette.White.copy(alpha = 1f - local / .4f), 10f + local * 40f, at, style = Stroke(2f))
    }
}

private fun DrawScope.flows(phase: Float?) {
    for (i in 0..2) slab(292f, 104f - i * 22f, Size(34f, 34f), 14f, 12, Palette.Ember)
    val up = Path().apply { moveTo(130f, 205f); cubicTo(110f, 70f, 190f, 30f, 252f, 70f) }
    val down = Path().apply { moveTo(300f, 130f); cubicTo(320f, 190f, 300f, 230f, 230f, 232f) }
    listOf(up to Palette.Ember, down to Palette.Snow).forEach { (path, color) ->
        drawPath(path, color.copy(alpha = .85f), style = Stroke(7f, cap = StrokeCap.Round))
        val measure = PathMeasure().apply { setPath(path, false) }
        for (j in 0..1) {
            val share = ((phase ?: 0f) + .25f + j * .5f) % 1f
            packet(measure.getPosition(measure.length * share))
        }
    }
}

private fun DrawScope.packet(at: Offset) = translate(at.x, at.y) {
    fun face(color: Color, vararg p: Float) {
        val path = Path().apply {
            moveTo(p[0], p[1])
            for (i in 2 until p.size step 2) lineTo(p[i], p[i + 1])
            close()
        }
        drawPath(path, color)
    }
    face(Palette.Snow, 0f, -12f, 14f, -5f, 0f, 2f, -14f, -5f)
    face(Palette.Crimson, -14f, -5f, 0f, 2f, 0f, 16f, -14f, 9f)
    face(Palette.CrimsonDeep, 0f, 2f, 14f, -5f, 14f, 9f, 0f, 16f)
}
