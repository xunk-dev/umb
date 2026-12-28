package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OrbitBadge(icon: AppIcon, modifier: Modifier = Modifier, side: Dp = 128.dp) {
    val colors = Theme.colors
    MotionBox(modifier.size(side), Alignment.Center) { running ->
        val spin = rememberLoop(running, millis = 18000, to = 360f)
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val thin = Stroke(1.dp.toPx())
            drawCircle(colors.accent.copy(alpha = 0.35f), r * 0.96f, style = thin)
            drawCircle(colors.accentBright.copy(alpha = 0.5f), r * 0.7f, style = thin)
            rotate(spin.value) {
                val dashes = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()))
                drawCircle(colors.accent.copy(alpha = 0.7f), r * 0.84f, style = Stroke(1.dp.toPx(), pathEffect = dashes))
                val box = Size(r * 1.4f, r * 1.4f)
                drawArc(colors.accentBright, 90f, 100f, false, center - Offset(r * 0.7f, r * 0.7f), box, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                listOf(20f to 3.dp, 150f to 4.dp, 290f to 2.5.dp).forEach { (deg, dot) ->
                    val a = deg * Math.PI.toFloat() / 180f
                    drawCircle(if (dot > 3.dp) colors.accentBright else colors.textPrimary, dot.toPx(), center + Offset(cos(a), sin(a)) * (r * 0.84f))
                }
            }
            drawCircle(colors.accent, r * 0.53f)
        }
        AppIconView(icon, colors.onAccent, size = side * 0.3f)
    }
}

private val BLIPS = listOf(-0.3f to -0.55f, 0.45f to -0.35f, -0.5f to -0.18f, 0.62f to 0.18f, 0.27f to 0.5f)

@Composable
fun RadarArt(modifier: Modifier = Modifier, side: Dp = 216.dp) {
    val colors = Theme.colors
    MotionBox(modifier.size(side)) { running ->
        val sweep = rememberLoop(running, millis = 2400, to = 360f)
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            listOf(1f, 0.72f, 0.44f).forEach { drawCircle(colors.accent.copy(alpha = 0.4f), r * it - 1.dp.toPx(), style = Stroke(1.dp.toPx())) }
            rotate(sweep.value) { drawArc(colors.accent.copy(alpha = 0.35f), -125f, 60f, true) }
            BLIPS.forEachIndexed { i, (x, y) ->
                val ink = if (i % 2 == 0) colors.textSecondary else colors.accentBright
                drawCircle(ink, 4.dp.toPx(), center + Offset(x, y) * r)
            }
        }
    }
}
