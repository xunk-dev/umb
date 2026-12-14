package com.umbra.browser.lock

import android.app.Activity
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.unit.dp
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme

@Composable
fun LockGuard(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        content()
        if (LockGate.locked) LockScreen()
    }
}

@Composable
private fun LockScreen() {
    val context = LocalContext.current
    val store = remember { LockStore(context.applicationContext) }
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val wrong = stringResource(R.string.lock_wrong)
    val wait = stringResource(R.string.lock_wait)
    BackHandler(true) { (context as? Activity)?.moveTaskToBack(true) }
    fun submit() {
        if (pin.length < LockOps.MIN_LEN) return
        val now = SystemClock.elapsedRealtime()
        when (store.verify(pin, now)) {
            LockStore.Result.OK -> LockGate.unlock()
            LockStore.Result.WRONG -> message = wrong
            LockStore.Result.WAIT -> message = wait.format(java.util.Locale.ROOT, (store.waitMs(now) + 999L) / 1000L)
        }
        pin = ""
    }
    val sink = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxSize().background(Theme.colors.background).clickable(sink, null) {}, contentAlignment = Alignment.Center) {
        Column(Modifier.padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppText(stringResource(R.string.lock_title), style = AppType.title)
            AppText(message ?: stringResource(R.string.lock_prompt), style = AppType.caption, color = if (message != null) Theme.colors.accentBright else Theme.colors.textSecondary, maxLines = 3)
            PinPad(pin, { pin = it }, ::submit)
        }
    }
}
