package com.zerox00.browser.sound

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.theme.Theme
import kotlin.math.roundToInt

private val HANDLE_TOUCH = 32.dp
private val BAR_HEIGHT = 96.dp
private const val NUDGE_MS = 100L

@Composable
fun TrimBar(
    durationMs: Long,
    startMs: Long,
    endMs: Long,
    peaks: FloatArray,
    onChange: (Long, Long) -> Unit,
    onCommit: (Long, Long) -> Unit,
    modifier: Modifier = Modifier,
    cursor: Float? = null,
) {
    var trackPx by remember { mutableFloatStateOf(0f) }
    val range = TrimRange(durationMs, startMs, endMs, trackPx)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier.fillMaxWidth().height(BAR_HEIGHT)) {
            Box(Modifier.padding(horizontal = HANDLE_TOUCH).fillMaxWidth().onSizeChanged { trackPx = it.width.toFloat() }) {
                Track(range, peaks, cursor)
            }
            Handle(range, true, onChange, onCommit)
            Handle(range, false, onChange, onCommit)
        }
    }
}

private class TrimRange(val durationMs: Long, val startMs: Long, val endMs: Long, val trackPx: Float) {
    fun px(ms: Long): Float = if (durationMs > 0) trackPx * ms / durationMs else 0f

    fun fraction(ms: Long): Float = if (durationMs > 0) ms.toFloat() / durationMs else 0f

    val msPerPx: Float get() = if (trackPx > 0f) durationMs / trackPx else 0f
}

@Composable
private fun Track(range: TrimRange, peaks: FloatArray, cursor: Float?) {
    val needle = Theme.colors.textPrimary
    val lit = Theme.colors.accentBright
    val from = range.fraction(range.startMs)
    val to = range.fraction(range.endMs)
    Canvas(Modifier.fillMaxWidth().height(BAR_HEIGHT)) {
        drawWave(peaks, from, to, lit, lit.copy(alpha = 0.26f))
        cursor?.let { drawCursor(it, needle) }
    }
}

@Composable
private fun Handle(
    range: TrimRange,
    isStart: Boolean,
    onChange: (Long, Long) -> Unit,
    onCommit: (Long, Long) -> Unit,
) {
    val current by rememberUpdatedState(range)
    val change by rememberUpdatedState(onChange)
    val commit by rememberUpdatedState(onCommit)
    val position = if (isStart) range.startMs else range.endMs
    val name = stringResource(if (isStart) R.string.trim_start else R.string.trim_end)
    val state = stringResource(R.string.trim_seconds, position / 1000.0)
    val back = stringResource(R.string.trim_back)
    val forward = stringResource(R.string.trim_forward)
    fun nudge(delta: Long): Boolean {
        val moved = clampHandle(current.durationMs, current.startMs, current.endMs, isStart, position + delta)
        val start = if (isStart) moved else current.startMs
        val end = if (isStart) current.endMs else moved
        change(start, end)
        commit(start, end)
        return true
    }
    Box(
        Modifier
            .offset { IntOffset(range.px(position).roundToInt() + if (isStart) 0 else HANDLE_TOUCH.roundToPx(), 0) }
            .width(HANDLE_TOUCH)
            .fillMaxHeight()
            .semantics {
                contentDescription = name
                stateDescription = state
                customActions = listOf(
                    CustomAccessibilityAction(back) { nudge(-NUDGE_MS) },
                    CustomAccessibilityAction(forward) { nudge(NUDGE_MS) },
                )
            }
            .pointerInput(isStart) {
                var acc = 0f
                detectHorizontalDragGestures(
                    onDragStart = { acc = (if (isStart) current.startMs else current.endMs).toFloat() },
                    onDragEnd = { commit(current.startMs, current.endMs) },
                    onDragCancel = { commit(current.startMs, current.endMs) },
                ) { pointer, dx ->
                    pointer.consume()
                    acc += dx * current.msPerPx
                    val moved = clampHandle(current.durationMs, current.startMs, current.endMs, isStart, acc.toLong())
                    if (isStart) change(moved, current.endMs) else change(current.startMs, moved)
                }
            },
        contentAlignment = if (isStart) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.width(HANDLE_WIDTH).fillMaxHeight().background(Theme.colors.textPrimary, RoundedCornerShape(2.dp)))
    }
}

internal fun clampHandle(durationMs: Long, startMs: Long, endMs: Long, isStart: Boolean, value: Long): Long =
    if (isStart) {
        value.coerceIn(0L, endMs - SoundOps.MIN_TRIM_MS)
    } else {
        value.coerceIn(startMs + SoundOps.MIN_TRIM_MS, durationMs)
    }
