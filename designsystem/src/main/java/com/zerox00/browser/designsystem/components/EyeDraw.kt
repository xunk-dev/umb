package com.zerox00.browser.designsystem.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

internal class EyeFrame(val open: Float, val gx: Float, val gy: Float, val blink: Float, val pupil: Float)

internal class EyePaint(val accent: Color, val bright: Color, val rim: Color, val rimLit: Color)

internal fun DrawScope.drawEye(f: EyeFrame, p: EyePaint) {
    val o = f.open.coerceIn(0f, 1f)
    val lid = o * (1f - f.blink).coerceIn(0f, 1f)
    val c = Offset(size.width * (0.5f + f.gx * 0.08f), size.height * (0.5f + f.gy * 0.07f))
    val w = size.width * 0.34f
    val full = w * 0.61f
    if (lid > 0.08f) {
        val halo = size.width * 0.55f
        drawCircle(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.45f * lid), Color.Transparent), c, halo), halo, c)
        val fill = Brush.radialGradient(0f to Color.White, 0.55f to Color.White, 1f to p.bright, center = c, radius = w * 1.1f)
        drawPath(guardEye(c, w, full * lid, -1f), fill)
    } else {
        val closed = Path().apply {
            moveTo(c.x - w, c.y - full * 0.1f)
            quadraticTo(c.x, c.y + full * 0.6f, c.x + w, c.y - full * 0.4f)
        }
        drawPath(closed, lerp(p.rim, p.rimLit, o), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
    }
}
