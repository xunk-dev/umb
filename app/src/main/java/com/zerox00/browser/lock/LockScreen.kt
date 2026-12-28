package com.zerox00.browser.lock

import android.app.Activity
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LockGuard(content: @Composable () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(LockGate.locked) { (context as? Activity)?.let(LockGate::secure) }
    Box(Modifier.fillMaxSize()) {
        val hidden = if (LockGate.locked) Modifier.clearAndSetSemantics {} else Modifier
        Box(Modifier.fillMaxSize().then(hidden)) { content() }
        if (LockGate.locked) LockScreen()
    }
}

@Composable
private fun LockScreen() {
    val context = LocalContext.current
    val store = remember { LockStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var misses by remember { mutableStateOf(0) }
    var checking by remember { mutableStateOf(false) }
    var opening by remember { mutableStateOf(false) }
    val seconds = rememberWaitSeconds(store, misses)
    val busy = checking || opening || seconds > 0L
    BackHandler(true) { (context as? Activity)?.moveTaskToBack(true) }
    LaunchedEffect(opening) {
        if (opening) {
            delay(OPEN_MS)
            LockGate.unlock()
        }
    }
    fun submit() {
        if (busy || pin.length < LockOps.MIN_LEN) return
        val typed = pin
        checking = true
        scope.launch {
            val result = withContext(Dispatchers.Default) { store.verify(typed, SystemClock.elapsedRealtime()) }
            if (result == LockStore.Result.OK) {
                opening = true
            } else {
                wrong = true
                misses++
                pin = ""
            }
            checking = false
        }
    }
    AutoSubmit(pin, store.pinLength(), ::submit)
    val note = lockNote(seconds, wrong)
    val face = VaultFace(stringResource(R.string.lock_title), note, wrong || seconds > 0L, opening, opening, misses, seconds > 0L)
    VaultScreen(face, pin, { if (!busy) pin = it }, ::submit)
}

@Composable
private fun lockNote(seconds: Long, wrong: Boolean): String = when {
    seconds > 0L -> stringResource(R.string.lock_wait, seconds.toInt())
    wrong -> stringResource(R.string.lock_wrong)
    else -> stringResource(R.string.lock_prompt)
}

private const val OPEN_MS = 700L
