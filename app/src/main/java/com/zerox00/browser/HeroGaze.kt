package com.zerox00.browser

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import com.zerox00.browser.designsystem.components.EYES_CENTER_X
import com.zerox00.browser.designsystem.components.EYES_CENTER_Y
import com.zerox00.browser.designsystem.components.MASCOT_ART
import kotlin.math.min

private const val REACH = 15f
private const val PULL = 0.034f

internal fun Modifier.followFinger(unit: Dp): Modifier = pointerInput(unit) {
    awaitPointerEventScope {
        while (true) {
            val touch = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.pressed }
            if (touch == null) {
                Life.target = Offset.Zero
                continue
            }
            val step = unit.toPx()
            val mascot = step * HeroGeometry.MASCOT_SIZE
            val faceX = size.width / 2f + mascot * (EYES_CENTER_X / MASCOT_ART - 0.5f)
            val faceY = step * HeroGeometry.MASCOT_TOP + mascot * EYES_CENTER_Y / MASCOT_ART
            val away = touch.position - Offset(faceX, faceY)
            val length = away.getDistance().coerceAtLeast(1f)
            Life.target = away * (min(REACH, length / (step * PULL)) / length)
        }
    }
}
