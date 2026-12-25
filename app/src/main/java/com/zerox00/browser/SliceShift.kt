package com.zerox00.browser

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlin.math.PI
import kotlin.math.sin

private const val SLICES = 9

@Composable
internal fun Modifier.sliceShift(away: () -> Float, side: Int): Modifier {
    val layer = rememberGraphicsLayer()
    val ghost = rememberGraphicsLayer()
    return drawWithContent {
        val bend = sin(away() * PI).toFloat()
        if (bend < 0.01f) {
            drawContent()
        } else {
            layer.record { this@drawWithContent.drawContent() }
            ghost.record { drawLayer(layer) }
            ghost.colorFilter = ColorFilter.tint(Color(0xFFFF2846), BlendMode.SrcIn)
            ghost.alpha = 0.25f * bend
            val height = size.height / SLICES
            repeat(SLICES) { i ->
                val shift = side * bend * size.width * (0.02f + 0.025f * ((i * 5) % 4))
                clipRect(top = i * height, bottom = (i + 1) * height) {
                    translate(left = shift * 1.7f) { drawLayer(ghost) }
                    translate(left = shift) { drawLayer(layer) }
                }
            }
        }
    }
}
