package com.zerox00.browser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.lock.AutoSubmit
import com.zerox00.browser.lock.LockFlow
import com.zerox00.browser.lock.LockStore
import com.zerox00.browser.lock.rememberWaitSeconds
import com.zerox00.browser.lock.LockStep
import com.zerox00.browser.lock.VaultFace
import com.zerox00.browser.lock.VaultScreen
import kotlinx.coroutines.delay

private const val SEAL_MS = 1400L

@Composable
internal fun PinEntry(flow: LockFlow) {
    val choosing = flow.step == LockStep.SET_NEW || flow.step == LockStep.CONFIRM
    val note = flow.message ?: R.string.lock_new_note.takeIf { flow.step == LockStep.SET_NEW }
    val alert = flow.message != null && flow.message != R.string.lock_new_prompt
    val context = LocalContext.current
    val store = remember { LockStore(context.applicationContext) }
    val verifying = !choosing && !flow.sealed
    val wait = rememberWaitSeconds(store, flow.misses)
    val seconds = if (verifying) wait else 0L
    AutoSubmit(flow.pin, flow.autoLength(), flow::submit)
    val face = VaultFace(
        title = stringResource(if (flow.sealed) R.string.lock_protected else stepLabel(flow.step)),
        note = when {
            flow.sealed -> stringResource(R.string.lock_saved)
            seconds > 0L -> stringResource(R.string.lock_wait, seconds.toInt())
            else -> note?.let { stringResource(it) }.orEmpty()
        },
        alert = alert && !flow.sealed,
        open = choosing && !flow.sealed,
        done = flow.sealed,
        misses = flow.misses,
        frozen = seconds > 0L,
    )
    LaunchedEffect(flow.sealed) {
        if (flow.sealed) {
            delay(SEAL_MS)
            flow.finish()
        }
    }
    VaultScreen(face, flow.pin, { if (!flow.sealed && seconds == 0L) flow.pin = it }, flow::submit, onBack = flow::cancel)
}

private fun stepLabel(step: LockStep): Int = when (step) {
    LockStep.SET_NEW -> R.string.lock_step_new
    LockStep.CONFIRM -> R.string.lock_step_confirm
    LockStep.VERIFY_CAPTURE -> R.string.lock_step_capture
    LockStep.VERIFY_DELAY -> R.string.lock_step_delay
    else -> R.string.lock_step_current
}
