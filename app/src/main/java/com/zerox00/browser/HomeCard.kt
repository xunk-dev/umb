package com.zerox00.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.Palette

private val CARD_SHAPE = RoundedCornerShape(28.dp)

internal fun Modifier.siteCard(): Modifier {
    val fill = Brush.verticalGradient(
        listOf(Palette.CloakTop.copy(alpha = 0.93f), Palette.CloakLow.copy(alpha = 0.97f)),
    )
    val edge = Brush.verticalGradient(
        0f to Palette.DockRim.copy(alpha = 0.45f), 0.25f to Palette.GlassBorder, 1f to Palette.GlassFill,
    )
    return shadow(14.dp, CARD_SHAPE).clip(CARD_SHAPE).background(fill).border(1.dp, edge, CARD_SHAPE).sweep()
}

private fun Modifier.sweep(): Modifier = drawWithContent {
    drawContent()
    val at = Intro.seg(4.05f, 4.75f)
    if (at <= 0f || at >= 1f) return@drawWithContent
    val x = size.width * (Intro.smooth(4.05f, 4.75f) * 1.8f - 0.4f)
    val half = size.width * 0.17f
    val brush = Brush.linearGradient(
        listOf(Color.Transparent, Palette.GlassOutline, Color.Transparent),
        start = Offset(x - half, 0f),
        end = Offset(x + half, half * 1.4f),
    )
    drawRect(brush, blendMode = BlendMode.Plus)
}
