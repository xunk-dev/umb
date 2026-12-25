package com.zerox00.browser.lock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.rememberLoop
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.theme.AppColors
import com.zerox00.browser.designsystem.theme.Theme

private const val VIEW = 230f
private const val SLOTS = 8
private const val SHACKLE = "M97 108V94a18 18 0 0 1 36 0v14"

@Composable
fun VaultDial(length: Int, open: Boolean, done: Boolean, side: Int) {
    val colors = Theme.colors
    val turn by animateFloatAsState(if (done) 360f else length * 45f, spring(0.55f, 180f), label = "vaultTurn")
    val lift by animateFloatAsState(if (open) 13f else 0f, spring(0.4f, 300f), label = "vaultLift")
    val spin = rememberLoop(rememberMotionAllowed(), millis = 22000, to = 360f)
    Canvas(Modifier.size(side.dp)) {
        scale(size.width / VIEW, Offset.Zero) {
            val mid = Offset(VIEW / 2, VIEW / 2)
            rotate(spin.value, mid) {
                val dashes = PathEffect.dashPathEffect(floatArrayOf(4f, 8f))
                drawCircle(colors.accent.copy(alpha = 0.4f), 108f, mid, style = Stroke(1f, pathEffect = dashes))
            }
            rotate(turn, mid) { arcs(colors, if (done) SLOTS else length) }
            drawCircle(colors.card, 62f, mid)
            drawCircle(colors.cardBorder, 62f, mid, style = Stroke(1f))
            body(colors, lift)
        }
    }
}

private fun DrawScope.arcs(colors: AppColors, lit: Int) {
    repeat(SLOTS) { index ->
        val color = if (index < lit) colors.accentBright else colors.glassBorderActive
        drawArc(color, -86f + index * 45f, 37f, false, Offset(27f, 27f), Size(176f, 176f), style = Stroke(12f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.body(colors: AppColors, lift: Float) {
    val shackle = PathParser().parsePathString(SHACKLE).toPath().apply { translate(Offset(0f, -lift)) }
    drawPath(shackle, colors.textPrimary, style = Stroke(7f, cap = StrokeCap.Round))
    drawRoundRect(colors.accent, Offset(87f, 106f), Size(56f, 44f), CornerRadius(11f))
    drawCircle(colors.onAccent, 6f, Offset(115f, 128f))
}

@Composable
fun VaultDots(count: Int, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier.height(36.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(maxOf(LockOps.MIN_LEN, count)) { Dot(it < count) }
        }
    }
}

@Composable
private fun Dot(filled: Boolean) {
    val colors = Theme.colors
    val grow by animateFloatAsState(if (filled) 1f else 0f, spring(0.35f, 500f), label = "dotGrow")
    val fill by animateColorAsState(if (filled) colors.accentBright else Color.Transparent, label = "dotFill")
    Canvas(Modifier.size(14.dp)) {
        val r = size.minDimension / 2f * (1f + 0.3f * grow)
        drawCircle(colors.accentBright.copy(alpha = (0.28f * grow).coerceIn(0f, 1f)), r * 1.7f)
        drawCircle(fill, r)
        drawCircle(colors.accentBright, r, style = Stroke(2.dp.toPx()))
    }
}
