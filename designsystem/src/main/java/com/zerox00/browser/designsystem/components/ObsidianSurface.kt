package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.designsystem.theme.Theme

enum class ObsidianTone(val ink: Color) {
    Lit(Palette.White),
    Dim(Palette.Snow),
    Ember(Palette.Ember),
}

@Composable
internal fun pressScale(source: MutableInteractionSource): State<Float> = bounceScale(source)

internal fun Modifier.pressed(scale: State<Float>): Modifier =
    graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }

@Composable
internal fun Modifier.obsidian(tone: ObsidianTone, scale: State<Float>): Modifier {
    val colors = Theme.colors
    val rim = when (tone) {
        ObsidianTone.Lit -> colors.accentBright.copy(alpha = 0.45f)
        ObsidianTone.Dim -> Color.White.copy(alpha = 0.12f)
        ObsidianTone.Ember -> Palette.DockRim.copy(alpha = 0.55f)
    }
    return this
        .pressed(scale)
        .clip(AppShape.Pill)
        .drawBehind { drawObsidian(tone == ObsidianTone.Lit, colors.accent, Palette.Ember) }
        .border(1.dp, rim, AppShape.Pill)
}

private fun DrawScope.drawObsidian(lit: Boolean, accent: Color, bright: Color) {
    drawRect(Brush.verticalGradient(listOf(Palette.Graphite, Palette.LidLow)))
    if (lit) drawGlow(accent)
    val y = 1.dp.toPx()
    drawLine(Color.White.copy(alpha = 0.16f), Offset(size.height / 2f, y), Offset(size.width - size.height / 2f, y), 1.dp.toPx())
    if (lit) drawGlowLine(bright)
}

private fun DrawScope.drawGlow(accent: Color) {
    val radius = minOf(size.width * 0.6f, size.height * 2.4f)
    val c = Offset(size.width / 2f, size.height * 1.15f)
    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.5f), Color.Transparent), c, radius), radius, c)
}

private fun DrawScope.drawGlowLine(bright: Color) {
    val y = size.height - 1.dp.toPx()
    val x0 = size.width * 0.24f
    val x1 = size.width * 0.76f
    val line = Brush.horizontalGradient(listOf(Color.Transparent, bright, Color.Transparent), startX = x0, endX = x1)
    drawLine(line, Offset(x0, y), Offset(x1, y), 5.dp.toPx(), alpha = 0.3f)
    drawLine(line, Offset(x0, y), Offset(x1, y), 2.dp.toPx())
}
