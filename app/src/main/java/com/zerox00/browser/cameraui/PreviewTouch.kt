package com.zerox00.browser.cameraui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import com.zerox00.browser.camera.CameraLook
import kotlin.math.abs

private const val TWIST = 40f
private const val SMALLEST = 0.5f
private const val REACH = 0.5f

@Composable
fun Modifier.previewTouch(look: CameraLook, onDraft: (CameraLook) -> Unit, onCommit: (CameraLook) -> Unit): Modifier {
    val latest by rememberUpdatedState(look)
    val draftTo by rememberUpdatedState(onDraft)
    val commit by rememberUpdatedState(onCommit)
    return pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var draft = latest
            var twist = 0f
            var travel = Offset.Zero
            var moving = false
            do {
                val event = awaitPointerEvent()
                twist += event.calculateRotation()
                travel += event.calculatePan()
                moving = moving || travel.getDistance() > viewConfiguration.touchSlop || event.calculateZoom() != 1f
                if (moving) {
                    draft = draft.moved(event, size)
                    if (abs(twist) > TWIST) {
                        draft = draft.twisted(twist > 0f)
                        twist = 0f
                    }
                    draftTo(draft)
                    event.changes.forEach { it.consume() }
                }
            } while (event.changes.any { it.pressed })
            if (moving) commit(draft)
        }
    }.pointerInput(Unit) {
        detectTapGestures(onDoubleTap = { commit(latest.doubled()) })
    }
}

private fun CameraLook.moved(event: PointerEvent, size: IntSize): CameraLook {
    val pan = event.calculatePan()
    return copy(
        zoom = (zoom * event.calculateZoom()).coerceIn(SMALLEST, CameraLook.MAX_ZOOM),
        panX = (panX + pan.x / size.width).coerceIn(-REACH, REACH),
        panY = (panY + pan.y / size.height).coerceIn(-REACH, REACH),
    )
}

private fun CameraLook.twisted(clockwise: Boolean): CameraLook =
    if (clockwise) turned() else turned().turned().turned()

private fun CameraLook.doubled(): CameraLook =
    if (zoom > 1f) copy(zoom = 1f, panX = 0f, panY = 0f) else copy(zoom = 2f)
