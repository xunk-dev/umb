package com.umbra.browser

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GlassButton
import com.umbra.browser.designsystem.components.SectionTitle
import com.umbra.browser.designsystem.components.GlassCard
import com.umbra.browser.designsystem.components.GlassToggle
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.lock.LockGate
import com.umbra.browser.lock.LockFlow
import com.umbra.browser.lock.LockOps
import com.umbra.browser.lock.LockStep
import com.umbra.browser.lock.LockStore
import com.umbra.browser.lock.PinPad

@Composable
fun LockCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { LockStore(context.applicationContext) }
    var on by remember { mutableStateOf(store.enabled()) }
    val flow = remember {
        LockFlow(store) {
            on = store.enabled()
            (context as? Activity)?.let(LockGate::secure)
        }
    }
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(AppIcon.LOCK, stringResource(R.string.lock_card_title))
            if (flow.step == LockStep.IDLE) {
                GlassToggle(stringResource(R.string.lock_toggle), on, flow::toggle)
                AppText(stringResource(R.string.lock_hint), style = AppType.caption, maxLines = 5)
                if (on) LockOptions(store, flow::changePin)
            } else {
                AppText(stringResource(stepLabel(flow.step)), style = AppType.label)
                PinPad(flow.pin, { flow.pin = it }, flow::submit)
                GlassButton(stringResource(R.string.lock_cancel), flow::cancel, icon = AppIcon.CROSS)
            }
            flow.message?.let { AppText(stringResource(it), style = AppType.caption, color = Theme.colors.accentBright, maxLines = 3) }
        }
    }
}

private fun stepLabel(step: LockStep): Int = when (step) {
    LockStep.SET_NEW -> R.string.lock_step_new
    LockStep.CONFIRM -> R.string.lock_step_confirm
    else -> R.string.lock_step_current
}

@Composable
private fun LockOptions(store: LockStore, onChange: () -> Unit) {
    var delay by remember { mutableStateOf(store.delayMs()) }
    AppText(stringResource(R.string.lock_delay), style = AppType.caption)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        LockOps.DELAYS_MS.forEach { value ->
            GlassButton(delayText(value), {
                store.setDelay(value)
                delay = value
            }, primary = value == delay)
        }
    }
    GlassButton(stringResource(R.string.lock_change), onChange, icon = AppIcon.LOCK)
}

@Composable
private fun delayText(ms: Long): String = when (ms) {
    0L -> stringResource(R.string.lock_delay_now)
    else -> stringResource(R.string.lock_delay_min, (ms / 60_000L).toInt())
}
