package com.zerox00.browser

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.sin

private const val SHRED_MS = 340

internal class Burst(val rect: Rect) {
    val progress = Animatable(0f)
}

@Composable
internal fun Shred(burst: Burst, onDone: () -> Unit) {
    LaunchedEffect(burst) {
        burst.progress.animateTo(1f, tween(SHRED_MS, easing = LinearEasing))
        onDone()
    }
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.MONOSPACE; isFakeBoldText = true }
    }
    Canvas(Modifier) { glyphs(burst.rect, burst.progress.value, paint) }
}

private fun noise(n: Int): Float = (sin(n * 127.1 + 11.7) * 43758.5453).mod(1.0).toFloat()

private fun DrawScope.glyphs(rect: Rect, p: Float, paint: Paint) = drawIntoCanvas { canvas ->
    val step = 14f * density
    var n = 0
    var y = rect.top + step / 2
    while (y < rect.bottom) {
        var x = rect.left + step / 2
        while (x < rect.right) {
            val h = noise(n + 9)
            val born = 0.55f * ((x - rect.left) + (y - rect.top)) / (rect.width + rect.height)
            val age = ((p - born) / 0.45f).coerceIn(0f, 1f)
            val out = 1f - (1f - age) * (1f - age)
            paint.color = 0xFFE6183A.toInt()
            paint.alpha = (255 * (1f - age * age)).toInt()
            paint.textSize = (9f + h * 8f) * density
            val dx = (h - 0.5f) * 120f * out * density
            val dy = (30f * age * age - (20f + noise(n + 31) * 110f) * out) * density
            canvas.nativeCanvas.drawText(if (noise(n + 31) > 0.5f) "0" else "x", x + dx, y + dy, paint)
            x += step
            n++
        }
        y += step
    }
}
