package com.zerox00.browser.sound

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val FINE_MS = 100L
private const val COARSE_MS = 1000L
private const val FINE_REPEATS = 10
private const val HOLD_DELAY_MS = 400L
private const val REPEAT_MS = 90L

@Composable
fun TrimSteps(durationMs: Long, draft: SoundDraft, onDone: (Long, Long) -> Unit) {
    val (start, end) = draft.range
    fun move(isStart: Boolean, delta: Long) {
        val (from, to) = draft.range
        val value = clampHandle(durationMs, from, to, isStart, (if (isStart) from else to) + delta)
        draft.range = if (isStart) value to to else from to value
    }
    val done = { onDone(draft.range.first, draft.range.second) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Stepper(stringResource(R.string.trim_start), start, { move(true, it) }, done)
                Stepper(stringResource(R.string.trim_end), end, { move(false, it) }, done)
            }
            AppText(SoundOps.durationLabel(end - start), style = AppType.rowTitle, color = Theme.colors.textPrimary)
        }
    }
}

@Composable
private fun Stepper(name: String, valueMs: Long, onStep: (Long) -> Unit, onDone: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton("−", name + " " + stringResource(R.string.trim_back), { onStep(-it) }, onDone)
        AppText(SoundOps.durationLabel(valueMs), style = AppType.small, color = Theme.colors.textMuted, maxLines = 1)
        StepButton("+", name + " " + stringResource(R.string.trim_forward), onStep, onDone)
    }
}

@Composable
private fun StepButton(sign: String, label: String, onStep: (Long) -> Unit, onDone: () -> Unit) {
    val step by rememberUpdatedState(onStep)
    val done by rememberUpdatedState(onDone)
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .size(40.dp, 44.dp)
            .semantics {
                contentDescription = label
                role = Role.Button
                onClick {
                    step(FINE_MS)
                    done()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    var count = 0
                    val repeat = scope.launch {
                        delay(HOLD_DELAY_MS)
                        while (true) {
                            step(if (count < FINE_REPEATS) FINE_MS else COARSE_MS)
                            count++
                            delay(REPEAT_MS)
                        }
                    }
                    val released = tryAwaitRelease()
                    repeat.cancel()
                    if (released && count == 0) step(FINE_MS)
                    if (released || count > 0) done()
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        AppText(sign, style = AppType.heading, color = Theme.colors.textPrimary)
    }
}
