package com.zerox00.browser.web

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.camera.CameraLook
import com.zerox00.browser.cameraui.VideoPreview
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val SAVE_WAIT_MS = 200L
private const val FIT_ZOOM = 0.7f
private const val STEP = 1.1f

@Composable
internal fun NoteCircle(path: String, look: CameraLook, change: (CameraLook) -> Unit) {
    var draft by remember(path, look) { mutableStateOf(look) }
    val save by rememberUpdatedState(change)
    LaunchedEffect(draft) {
        if (draft == look) return@LaunchedEffect
        delay(SAVE_WAIT_MS)
        save(draft)
    }
    fun zoomed(by: Float) = (draft.zoom * by).coerceIn(CameraLook.MIN_ZOOM, CameraLook.MAX_ZOOM)
    Box(
        Modifier.size(260.dp).clip(CircleShape).background(Color.Black).pointerInput(path, look) {
            detectTransformGestures { _, pan, zoom, _ ->
                draft = draft.copy(
                    zoom = zoomed(zoom),
                    panX = (draft.panX + pan.x / size.width).coerceIn(-1f, 1f),
                    panY = (draft.panY + pan.y / size.height).coerceIn(-1f, 1f),
                )
            }
        },
    ) {
        key(path) { VideoPreview(path, draft, false, Modifier.size(260.dp)) }
    }
    AppText("${(draft.zoom * 100).roundToInt()}%")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton("-", { draft = draft.copy(zoom = zoomed(1f / STEP)) })
        GlassButton("+", { draft = draft.copy(zoom = zoomed(STEP)) })
        GlassButton(stringResource(R.string.note_fill), { draft = draft.copy(zoom = 1f, panX = 0f, panY = 0f) })
        GlassButton(stringResource(R.string.note_fit), { draft = draft.copy(zoom = FIT_ZOOM, panX = 0f, panY = 0f) })
    }
    GlassButton(stringResource(R.string.note_mute), { change(draft.copy(mute = !draft.mute)) }, primary = draft.mute)
}
