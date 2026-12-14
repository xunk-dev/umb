package com.umbra.browser

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.BackHeader
import com.umbra.browser.designsystem.components.HubButton
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.components.HubToggleRow
import com.umbra.browser.designsystem.components.OrbitBadge
import com.umbra.browser.designsystem.components.SegmentedControl
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.lock.LockFlow
import com.umbra.browser.lock.LockGate
import com.umbra.browser.lock.LockOps
import com.umbra.browser.lock.LockStep
import com.umbra.browser.lock.LockStore
import com.umbra.browser.lock.PinPad
@Composable
fun PinScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { LockStore(context.applicationContext) }
    var on by remember { mutableStateOf(store.enabled()) }
    val flow = remember {
        LockFlow(store) {
            on = store.enabled()
            (context as? Activity)?.let(LockGate::secure)
        }
    }
    BackHeader(stringResource(R.string.lock_card_title), stringResource(R.string.common_back), onBack)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { OrbitBadge(AppIcon.LOCK) }
    if (flow.step == LockStep.IDLE) {
        HubRows { HubToggleRow(AppIcon.LOCK, stringResource(R.string.lock_toggle), on, flow::toggle, divider = false) }
        if (on) LockOptions(store, flow::changePin)
    } else {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppText(stringResource(stepLabel(flow.step)), style = AppType.title, align = TextAlign.Center)
            PinPad(flow.pin, { flow.pin = it }, flow::submit)
            HubButton(stringResource(R.string.lock_cancel), flow::cancel, Modifier.fillMaxWidth(), primary = false, icon = AppIcon.CROSS)
        }
    }
    flow.message?.let { AppText(stringResource(it), style = AppType.label, color = Theme.colors.accentBright, maxLines = 3) }
    AppText(stringResource(R.string.lock_hint), Modifier.padding(top = 4.dp), AppType.small, Theme.colors.textMuted)
}

private fun stepLabel(step: LockStep): Int = when (step) {
    LockStep.SET_NEW -> R.string.lock_step_new
    LockStep.CONFIRM -> R.string.lock_step_confirm
    else -> R.string.lock_step_current
}

@Composable
private fun LockOptions(store: LockStore, onChange: () -> Unit) {
    var delay by remember { mutableStateOf(store.delayMs()) }
    AppText(stringResource(R.string.lock_delay), style = AppType.label, color = Theme.colors.textMuted)
    val labels = LockOps.DELAYS_MS.map { delayText(it) }
    SegmentedControl(labels, LockOps.DELAYS_MS.indexOf(delay).coerceAtLeast(0), { index ->
        val value = LockOps.DELAYS_MS[index]
        store.setDelay(value)
        delay = value
    })
    HubButton(stringResource(R.string.lock_change), onChange, Modifier.fillMaxWidth(), primary = false, icon = AppIcon.LOCK)
}

@Composable
private fun delayText(ms: Long): String = when (ms) {
    0L -> stringResource(R.string.lock_delay_now)
    else -> stringResource(R.string.lock_delay_min, (ms / 60_000L).toInt())
}
