package com.zerox00.browser.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.dashedOutline(color: Color, radius: Dp = 18.dp): Modifier = drawBehind {
    val line = 1.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(line / 2f, line / 2f),
        size = Size(size.width - line, size.height - line),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(line * 5f, line * 4f))),
    )
}
