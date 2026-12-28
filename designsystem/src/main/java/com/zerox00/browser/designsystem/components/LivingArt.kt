package com.zerox00.browser.designsystem.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.imageResource
import com.zerox00.browser.designsystem.R
import com.zerox00.browser.designsystem.theme.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

const val RIM_PAD = 40f

private const val COLS = 10
private const val ROWS = 32
private const val RIM_SPREAD = 3.5f
private const val RIM_STEPS = 12
private const val RIM_BLUR = 18f
private const val RIM_SOLID = 0.6f
private const val RIM_GONE = 0.76f

@Composable
fun rememberMascotArt(): ImageBitmap = ImageBitmap.imageResource(R.drawable.zerox_mascot_blind)

@Composable
fun rememberMascotRim(art: ImageBitmap): ImageBitmap = remember(art) { rimOf(art.asAndroidBitmap()).asImageBitmap() }

@Composable
fun LivingArt(art: ImageBitmap, modifier: Modifier = Modifier, pad: Float = 0f, warp: (Float, Float) -> Offset) {
    val vertices = remember { FloatArray((COLS + 1) * (ROWS + 1) * 2) }
    val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG) }
    Canvas(modifier) { drawMesh(art.asAndroidBitmap(), vertices, paint, pad, warp) }
}

private fun DrawScope.drawMesh(bitmap: Bitmap, vertices: FloatArray, paint: Paint, pad: Float, warp: (Float, Float) -> Offset) {
    val unit = size.minDimension / MASCOT_ART
    val span = MASCOT_ART + pad * 2f
    var at = 0
    for (row in 0..ROWS) {
        val y = span * row / ROWS - pad
        for (col in 0..COLS) {
            val moved = warp(span * col / COLS - pad, y)
            vertices[at++] = moved.x * unit
            vertices[at++] = moved.y * unit
        }
    }
    drawIntoCanvas { it.nativeCanvas.drawBitmapMesh(bitmap, COLS, ROWS, vertices, 0, null, 0, paint) }
}

private fun rimOf(source: Bitmap): Bitmap {
    val scale = source.width / MASCOT_ART
    val pad = RIM_PAD * scale
    val side = (source.width + pad * 2f).toInt()
    val shape = source.extractAlpha()
    val edge = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(edge)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.EmberDot.toArgb() }
    repeat(RIM_STEPS) { step ->
        val angle = 2f * PI.toFloat() * step / RIM_STEPS
        val reach = RIM_SPREAD * scale
        canvas.drawBitmap(shape, pad + cos(angle) * reach, pad + sin(angle) * reach, paint)
    }
    val cut = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
    canvas.drawBitmap(shape, pad, pad, cut)
    shape.recycle()
    return glowOf(edge, scale, pad)
}

private fun glowOf(edge: Bitmap, scale: Float, pad: Float): Bitmap {
    val out = Bitmap.createBitmap(edge.width, edge.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    val shift = IntArray(2)
    val blur = Paint().apply { maskFilter = BlurMaskFilter(RIM_BLUR * scale, BlurMaskFilter.Blur.NORMAL) }
    val halo = edge.extractAlpha(blur, shift)
    val tint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.CloakRimGlow.toArgb() }
    repeat(2) { canvas.drawBitmap(halo, shift[0].toFloat(), shift[1].toFloat(), tint) }
    canvas.drawBitmap(edge, 0f, 0f, null)
    val height = MASCOT_ART * scale
    val fade = Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        shader = LinearGradient(0f, pad + height * RIM_SOLID, 0f, pad + height * RIM_GONE, -0x1000000, 0, Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), fade)
    halo.recycle()
    edge.recycle()
    return out
}
