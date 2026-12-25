package com.zerox00.browser.designsystem.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path

internal fun guardEye(c: Offset, w: Float, h: Float, side: Float): Path = Path().apply {
    val i = -side * w
    val o = side * w
    moveTo(c.x + i, c.y + h * 0.25f)
    cubicTo(c.x + i * 0.55f, c.y - h * 0.85f, c.x + o * 0.45f, c.y - h * 1.15f, c.x + o, c.y - h * 0.55f)
    cubicTo(c.x + o * 0.8f, c.y + h * 0.7f, c.x + i * 0.3f, c.y + h * 1.05f, c.x + i, c.y + h * 0.25f)
    close()
}
