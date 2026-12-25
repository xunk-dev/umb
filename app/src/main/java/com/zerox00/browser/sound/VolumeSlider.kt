package com.zerox00.browser.sound

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.theme.Theme

private val TOUCH_HEIGHT = 44.dp
private val TRACK_HEIGHT = 6.dp
private val THUMB_WIDTH = 9.dp
private val THUMB_HEIGHT = 20.dp

@Composable
fun VolumeSlider(percent: Int, onChange: (Int) -> Unit, onCommit: (Int) -> Unit, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val colors = Theme.colors
    val change by rememberUpdatedState(onChange)
    val commit by rememberUpdatedState(onCommit)
    val latest by rememberUpdatedState(percent)
    val label = stringResource(R.string.sounds_volume)
    val more = stringResource(R.string.a11y_increase, label)
    val less = stringResource(R.string.a11y_decrease, label)
    fun nudge(delta: Int): Boolean {
        val value = (latest + delta).coerceIn(SoundOps.MIN_GAIN, SoundOps.MAX_GAIN)
        change(value)
        commit(value)
        return true
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(TOUCH_HEIGHT)
            .semantics {
                contentDescription = label
                stateDescription = "$percent%"
                customActions = listOf(
                    CustomAccessibilityAction(less) { nudge(-SoundOps.GAIN_STEP) },
                    CustomAccessibilityAction(more) { nudge(SoundOps.GAIN_STEP) },
                )
            }
            .volumeGestures(rtl, { latest }, { change(it) }, { commit(it) }),
    ) {
        drawSlider(percent, rtl, colors.background, colors.accentBright, colors.textPrimary)
    }
}

private fun Modifier.volumeGestures(
    rtl: Boolean,
    latest: () -> Int,
    change: (Int) -> Unit,
    commit: (Int) -> Unit,
): Modifier = this
    .pointerInput(rtl) {
        detectTapGestures { offset ->
            val value = SoundOps.gainAt(fractionAt(offset.x, size.width.toFloat(), rtl))
            change(value)
            commit(value)
        }
    }
    .pointerInput(rtl) {
        var last = latest()
        detectHorizontalDragGestures(
            onDragStart = { offset ->
                last = SoundOps.gainAt(fractionAt(offset.x, size.width.toFloat(), rtl))
                change(last)
            },
            onDragEnd = { commit(last) },
            onDragCancel = { commit(last) },
        ) { pointer, _ ->
            pointer.consume()
            last = SoundOps.gainAt(fractionAt(pointer.position.x, size.width.toFloat(), rtl))
            change(last)
        }
    }

private fun fractionAt(x: Float, width: Float, rtl: Boolean): Float {
    if (width <= 0f) return 0f
    val fraction = (x / width).coerceIn(0f, 1f)
    return if (rtl) 1f - fraction else fraction
}

private fun DrawScope.drawSlider(percent: Int, rtl: Boolean, track: Color, fill: Color, thumb: Color) {
    val height = TRACK_HEIGHT.toPx()
    val top = (size.height - height) / 2f
    val fraction = (percent / SoundOps.MAX_GAIN.toFloat()).coerceIn(0f, 1f)
    val at = if (rtl) size.width * (1f - fraction) else size.width * fraction
    val round = CornerRadius(height / 2f)
    drawRoundRect(track, Offset(0f, top), Size(size.width, height), round)
    val left = if (rtl) at else 0f
    val reach = if (rtl) size.width - at else at
    drawRoundRect(fill, Offset(left, top), Size(reach, height), round)
    val width = THUMB_WIDTH.toPx()
    val tall = THUMB_HEIGHT.toPx()
    val x = at.coerceIn(width / 2f, size.width - width / 2f)
    drawRoundRect(thumb, Offset(x - width / 2f, (size.height - tall) / 2f), Size(width, tall), CornerRadius(2.dp.toPx()))
}
