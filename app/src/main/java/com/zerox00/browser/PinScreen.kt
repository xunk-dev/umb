package com.zerox00.browser

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.designsystem.components.BackHeader
import com.zerox00.browser.lock.LockFlow
import com.zerox00.browser.lock.LockGate
import com.zerox00.browser.lock.LockStep
import com.zerox00.browser.lock.LockStore

@Composable
fun PinScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { LockStore(context.applicationContext) }
    var on by remember { mutableStateOf(store.enabled()) }
    var allow by remember { mutableStateOf(!store.captureBlocked()) }
    var help by remember { mutableStateOf(false) }
    val flow = remember {
        LockFlow(store) {
            on = store.enabled()
            allow = !store.captureBlocked()
            (context as? Activity)?.let(LockGate::secure)
        }
    }
    val idle = flow.step == LockStep.IDLE
    BackHandler(!idle, flow::cancel)
    BackHeader(stringResource(R.string.lock_card_title), stringResource(R.string.common_back), if (idle) onBack else flow::cancel)
    if (idle) {
        LockHero(on, store.delayMs()) { flow.toggle(true) }
        if (on) LockOptions(store, flow::delay, flow::changePin)
        CaptureOption(allow, on, flow::capture)
        LockHelpLink { help = true }
        if (on) LockDisable { flow.toggle(false) }
    } else {
        OverlaySlot { PinEntry(flow) }
    }
    if (help) LockHelp { help = false }
}
