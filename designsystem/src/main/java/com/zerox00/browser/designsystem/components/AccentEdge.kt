package com.zerox00.browser.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

fun Modifier.accentEdge(edge: Color, glow: Color): Modifier = drawBehind {
    val bar = 3.dp.toPx()
    val reach = 64.dp.toPx()
    val rtl = layoutDirection == LayoutDirection.Rtl
    val glowLeft = if (rtl) 0f else size.width - reach
    val barLeft = if (rtl) 0f else size.width - bar
    val stops = if (rtl) listOf(glow, Color.Transparent) else listOf(Color.Transparent, glow)
    drawRect(
        brush = Brush.horizontalGradient(stops, startX = glowLeft, endX = glowLeft + reach),
        topLeft = Offset(glowLeft, 0f),
        size = Size(reach, size.height),
    )
    drawRect(
        color = edge,
        topLeft = Offset(barLeft, size.height * 0.2f),
        size = Size(bar, size.height * 0.6f),
    )
}
