package com.zerox00.browser.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.sheetRim(color: Color, radius: Dp = 36.dp): Modifier = drawBehind {
    val reach = radius.toPx()
    val line = 1.dp.toPx()
    clipRect(0f, 0f, size.width, reach) {
        drawRoundRect(
            color,
            Offset(line / 2f, line / 2f),
            Size(size.width - line, size.height - line),
            CornerRadius(reach),
            Stroke(line),
        )
    }
}
