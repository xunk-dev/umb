package com.zerox00.browser.web

import com.zerox00.browser.CrossOrigin
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.*
import com.zerox00.browser.designsystem.R
import com.zerox00.browser.designsystem.components.rememberMotionAllowed

private const val CROSS_MS = 350
private val DARK = Color(0xFF040305)
private val RED = Color(0xFFE6183A)
private val HOOD = floatArrayOf(518.0f, 290.0f, 513.8f, 296.5f, 509.3f, 302.5f, 503.6f, 308.0f, 497.6f, 312.9f, 492.4f, 317.4f, 487.0f, 321.5f, 482.4f, 325.5f, 477.7f, 329.0f, 472.9f, 332.2f, 469.7f, 336.0f, 465.5f, 339.0f, 462.0f, 342.3f, 459.2f, 346.0f, 455.4f, 348.9f, 452.2f, 352.2f, 448.9f, 355.4f, 445.4f, 358.4f, 442.3f, 362.0f, 439.0f, 365.5f, 435.5f, 368.8f, 432.2f, 372.9f, 429.0f, 377.7f, 425.5f, 382.4f, 421.5f, 387.0f, 418.0f, 394.3f, 413.5f, 400.5f, 409.2f, 411.5f, 404.2f, 425.3f, 398.2f, 445.8f, 390.0f, 443.0f, 382.5f, 432.8f, 376.2f, 421.3f, 370.6f, 412.5f, 365.7f, 404.4f, 360.8f, 399.1f, 356.6f, 392.7f, 352.4f, 388.0f, 348.1f, 384.1f, 344.1f, 380.0f, 340.5f, 375.7f, 336.1f, 373.0f, 331.8f, 370.1f, 327.7f, 366.9f, 323.1f, 364.3f, 318.6f, 361.4f, 314.2f, 358.3f, 309.2f, 355.4f, 304.2f, 352.3f, 297.7f, 349.9f, 291.3f, 347.0f, 284.0f, 344.0f, 276.7f, 340.4f, 267.7f, 336.9f, 259.7f, 332.3f, 249.9f, 327.5f, 240.3f, 321.8f, 231.0f, 315.2f, 223.9f, 307.5f, 221.2f, 298.8f, 221.0f, 290.0f, 224.2f, 281.3f, 228.9f, 273.1f, 235.9f, 265.6f, 242.3f, 258.6f, 250.9f, 252.7f, 256.9f, 246.7f, 264.0f, 241.6f, 272.2f, 237.5f, 277.7f, 232.8f, 284.3f, 229.0f, 291.0f, 225.7f, 296.2f, 221.8f, 302.2f, 218.9f, 307.5f, 215.7f, 312.9f, 212.9f, 317.7f, 209.7f, 322.7f, 206.8f, 327.7f, 204.2f, 332.8f, 201.9f, 338.0f, 199.9f, 342.8f, 197.3f, 347.7f, 195.0f, 352.4f, 192.0f, 357.6f, 190.1f, 362.3f, 186.6f, 367.8f, 185.3f, 372.9f, 182.3f, 378.4f, 179.6f, 384.1f, 178.2f, 390.0f, 176.0f, 396.1f, 174.2f, 402.3f, 172.6f, 408.6f, 172.5f, 415.2f, 171.6f, 421.6f, 172.2f, 427.7f, 174.0f, 433.7f, 176.1f, 440.0f, 177.6f, 445.4f, 181.3f, 450.5f, 185.2f, 455.9f, 188.5f, 460.5f, 192.9f, 465.5f, 196.7f, 470.3f, 200.8f, 474.9f, 205.1f, 479.2f, 209.7f, 484.0f, 213.9f, 487.9f, 218.9f, 492.3f, 223.6f, 497.4f, 228.0f, 501.4f, 233.3f, 505.1f, 238.8f, 509.5f, 244.1f, 512.7f, 250.1f, 515.6f, 256.4f, 519.1f, 262.6f, 520.4f, 269.4f, 521.3f, 276.2f, 519.8f, 283.2f)

private fun seg(p: Float, a: Float, b: Float) = ((p - a) / (b - a)).coerceIn(0f, 1f)
private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun ease(t: Float) = t * t * (3 - 2 * t)

private fun hoodPath(): Path {
    var q = List(HOOD.size / 2) { Offset(HOOD[it * 2] - 390f, HOOD[it * 2 + 1] - 290f) }
    val n = q.size
    val tip = q.indices.maxBy { q[it].y }
    repeat(4) {
        q = q.mapIndexed { i, p -> if (kotlin.math.abs(i - tip) < 3) p else (q[(i + n - 1) % n] + p * 2f + q[(i + 1) % n]) / 4f }
    }
    return Path().apply {
        val start = (q[n - 1] + q[0]) / 2f
        moveTo(start.x, start.y)
        q.forEachIndexed { i, p ->
            val end = (p + q[(i + 1) % n]) / 2f
            quadraticBezierTo(p.x, p.y, end.x, end.y)
        }
        close()
    }
}

@Composable
internal fun HoodCrossing(reverse: Boolean = false, onDone: () -> Unit = {}) {
    val motion = rememberMotionAllowed()
    val progress = remember { Animatable(if (reverse) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (motion) progress.animateTo(if (reverse) 0f else 1f, tween(if (reverse) 300 else CROSS_MS, easing = LinearEasing))
        onDone()
    }
    if (!motion || (!reverse && progress.value >= 1f)) return
    val ghost = ImageBitmap.imageResource(R.drawable.zerox_mascot_blind)
    val eyes = ImageBitmap.imageResource(R.drawable.zerox_eyes)
    val hood = remember { hoodPath() }
    Canvas(Modifier.fillMaxSize()) {
        val p = progress.value
        val unit = size.width / 390f
        val mid = Offset(size.width / 2f, size.height / 2f - 30f * unit)
        if (p < 0.7f) swallow(p, mid, unit, ghost, hood) else emerge(p, mid, unit, hood)
        hoodEyes(p, mid, unit, eyes)
    }
}

private fun DrawScope.swallow(p: Float, mid: Offset, unit: Float, ghost: ImageBitmap, hood: Path) {
    drawRect(Color(0xFF030204), alpha = seg(p, 0f, 0.12f) * 0.97f)
    val k0 = 72f / 640f
    val grow = Math.pow(seg(p, 0f, 0.44f).toDouble(), 1.6).toFloat()
    val k = k0 * Math.pow((6f / k0).toDouble(), grow.toDouble()).toFloat() * unit
    val left = 1f - seg(p, 0f, 0.4f)
    val from = CrossOrigin.point ?: Offset(mid.x, size.height * 0.62f)
    val move = 1f - left * left * left
    val y = mix(from.y, mid.y, move)
    withTransform({ translate(mix(from.x, mid.x, move), y); scale(k, k, Offset.Zero) }) {
        translate(-390f, -290f) {
            scale(640f / ghost.width, 640f / ghost.height, Offset.Zero) { drawImage(ghost, alpha = seg(p, 0f, 0.05f)) }
        }
        drawPath(hood, DARK, alpha = seg(p, 0f, 0.05f))
    }
    if (p > 0.44f) drawRect(DARK)
}

private fun DrawScope.emerge(p: Float, mid: Offset, unit: Float, hood: Path) {
    val r = ease(seg(p, 0.7f, 1f))
    val k = maxOf(0.02f, r * 7.5f) * unit
    val hole = Path().apply { addPath(hood) }
    hole.transform(Matrix().apply { translate(mid.x, mid.y); scale(k, k) })
    clipPath(hole, ClipOp.Difference) { drawRect(DARK) }
    drawPath(hole, RED, alpha = 1f - r * r, style = Stroke(5f * unit))
}

private fun DrawScope.hoodEyes(p: Float, mid: Offset, unit: Float, eyes: ImageBitmap) {
    val open = seg(p, 0.36f, 0.47f)
    val out = seg(p, 0.7f, 0.82f)
    val alpha = open * (1f - out)
    if (alpha <= 0f) return
    val lid = 1f - (1f - kotlin.math.abs(p - 0.6f) / 0.09f).coerceIn(0f, 1f) * 1.15f
    val s = (1.7f + out * 1.2f + seg(p, 0.36f, 0.7f) * 0.12f) * unit
    val h = maxOf(0.05f, open * lid.coerceIn(0.04f, 1f))
    listOf(Triple(350f, 275f, 76f), Triple(422f, 271f, 68f)).forEachIndexed { i, (cx, cy, w) ->
        val side = if (i == 0) -1f else 1f
        val at = Offset(mid.x + side * 78f * (1f + out * 0.5f) * unit, mid.y - (20f + out * 60f) * unit)
        withTransform({ translate(at.x, at.y); scale(s, s * h, Offset.Zero) }) {
            softEye(eyes, cx, cy, w, alpha)
        }
    }
}

internal fun DrawScope.softEye(eyes: ImageBitmap, cx: Float, cy: Float, w: Float, alpha: Float) {
    val box = Rect(-w / 2f, -32f, w / 2f, 32f)
    drawContext.canvas.saveLayer(box, Paint().apply { this.alpha = alpha })
    val src = eyes.width / 640f
    drawImage(
        eyes,
        srcOffset = IntOffset(((cx - w / 2f) * src).toInt(), ((cy - 32f) * src).toInt()),
        srcSize = IntSize((w * src).toInt(), (64f * src).toInt()),
        dstOffset = IntOffset((-w / 2f).toInt(), -32),
        dstSize = IntSize(w.toInt(), 64),
    )
    scale(1f, 64f / w, Offset.Zero) {
        drawRect(
            Brush.radialGradient(0f to Color.Black, 0.72f to Color.Black, 1f to Color.Transparent, center = Offset.Zero, radius = w / 2f),
            topLeft = Offset(-w / 2f, -w / 2f),
            size = androidx.compose.ui.geometry.Size(w, w),
            blendMode = BlendMode.DstIn,
        )
    }
    drawContext.canvas.restore()
}
