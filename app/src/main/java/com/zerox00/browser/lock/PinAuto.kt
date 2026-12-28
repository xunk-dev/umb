package com.zerox00.browser.lock

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

private const val LAST_DOT_MS = 120L
private const val TICK_MS = 250L

@Composable
fun AutoSubmit(pin: String, length: Int?, onSubmit: () -> Unit) {
    val submit by rememberUpdatedState(onSubmit)
    LaunchedEffect(pin, length) {
        if (length != null && pin.length == length) {
            delay(LAST_DOT_MS)
            submit()
        }
    }
}

@Composable
fun rememberWaitSeconds(store: LockStore, misses: Int): Long {
    fun left() = (store.waitMs(SystemClock.elapsedRealtime()) + 999L) / 1000L
    var seconds by remember { mutableStateOf(left()) }
    LaunchedEffect(misses) {
        seconds = left()
        while (seconds > 0L) {
            delay(TICK_MS)
            seconds = left()
        }
    }
    return seconds
}
