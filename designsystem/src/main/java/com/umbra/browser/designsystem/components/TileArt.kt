package com.umbra.browser.designsystem.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.theme.AppSpace
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArtTile(title: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit, art: @Composable () -> Unit) {
    val colors = Theme.colors
    Column(
        modifier
            .heightIn(min = 128.dp)
            .clip(AppShape.Hub)
            .background(colors.card, AppShape.Hub)
            .border(1.dp, colors.cardBorder, AppShape.Hub)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.fillMaxWidth().height(64.dp)) { art() }
        AppText(title, style = AppType.label.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
        AppText(value, style = AppType.caption, color = colors.textMuted, maxLines = 1)
    }
}

@Composable
fun SkyArt(sun: Boolean) {
    val colors = Theme.colors
    MotionBox(Modifier.fillMaxSize()) { running ->
        val float = rememberLoop(running, millis = 1750, easing = FastOutSlowInEasing, reverse = true)
        val spin = rememberLoop(running && sun, millis = 18000, to = 360f)
        Canvas(Modifier.fillMaxSize()) {
            val r = size.height * 0.34f
            drawCircle(colors.accent.copy(alpha = 0.18f), r * 1.3f, center)
            translate(top = -4.dp.toPx() * float.value) {
                if (sun) {
                    rotate(spin.value) { rays(r, colors.accentBright) }
                    drawCircle(colors.accentBright, r * 0.55f, center)
                } else {
                    drawPath(crescent(center, r), colors.accentBright)
                }
            }
            listOf(0.08f to 0.2f, 0.9f to 0.12f, 0.84f to 0.72f, 0.16f to 0.82f).forEachIndexed { i, (x, y) ->
                val glow = if (i % 2 == 0) float.value else 1f - float.value
                drawCircle(colors.textSecondary.copy(alpha = 0.3f + 0.6f * glow), 1.5.dp.toPx(), Offset(size.width * x, size.height * y))
            }
        }
    }
}

private fun crescent(at: Offset, r: Float): Path {
    val full = Path().apply { addOval(Rect(at, r)) }
    val cut = Path().apply { addOval(Rect(at + Offset(r * 0.5f, -r * 0.35f), r * 0.85f)) }
    return Path.combine(PathOperation.Difference, full, cut)
}

private fun DrawScope.rays(r: Float, color: androidx.compose.ui.graphics.Color) {
    repeat(8) { i ->
        val a = i * Math.PI.toFloat() / 4f
        val dir = Offset(cos(a), sin(a))
        drawLine(color, center + dir * (r * 0.75f), center + dir * (r * 1.05f), 2.dp.toPx())
    }
}

@Composable
fun BellArt(on: Boolean) {
    val colors = Theme.colors
    val fill = if (on) colors.accent else colors.glassBorderActive
    MotionBox(Modifier.fillMaxSize()) { running ->
        val phase = rememberLoop(running && on, millis = 3200)
        Canvas(Modifier.fillMaxSize()) {
            val u = size.height / 64f
            val cx = size.width / 2f
            rotate(swing(phase.value), Offset(cx, 8f * u)) {
                drawPath(bell(cx, u), fill)
                drawCircle(fill, 4f * u, Offset(cx, 9f * u))
                drawCircle(colors.textPrimary, 4f * u, Offset(cx, 55f * u))
                if (on) drawCircle(colors.textPrimary, 7f * u, Offset(cx + 15f * u, 17f * u))
            }
        }
    }
}

private fun swing(p: Float): Float = when {
    p < 0.08f -> 14f * p / 0.08f
    p < 0.16f -> 14f - 24f * (p - 0.08f) / 0.08f
    p < 0.24f -> -10f + 10f * (p - 0.16f) / 0.08f
    else -> 0f
}

private fun bell(cx: Float, u: Float): Path = Path().apply {
    moveTo(cx - 22f * u, 49f * u)
    cubicTo(cx - 14f * u, 42f * u, cx - 18f * u, 12f * u, cx, 12f * u)
    cubicTo(cx + 18f * u, 12f * u, cx + 14f * u, 42f * u, cx + 22f * u, 49f * u)
    close()
}

@Composable
fun MicWavesArt() {
    val colors = Theme.colors
    MotionBox(Modifier.fillMaxSize(), Alignment.Center) { running ->
        val phase = rememberLoop(running, millis = 2400)
        Canvas(Modifier.fillMaxSize()) {
            val r = size.height * 0.27f
            val p = phase.value
            drawCircle(colors.accentBright.copy(alpha = 0.9f * (1f - p)), size.height * 0.5f * (0.66f + 0.42f * p), center, style = Stroke(1.dp.toPx()))
            drawCircle(colors.accent, r, center)
            val lit = p > 0.3f && p < 0.7f
            val bar = Size(3.dp.toPx(), size.height * 0.22f)
            listOf(0.08f, 0.17f, 0.8f, 0.89f).forEach { x ->
                drawRoundRect(if (lit) colors.accentBright else colors.accent, Offset(size.width * x, center.y - bar.height / 2f), bar, CornerRadius(bar.width))
            }
        }
        AppIconView(AppIcon.MIC, colors.onAccent, size = AppSpace.Icon)
    }
}
