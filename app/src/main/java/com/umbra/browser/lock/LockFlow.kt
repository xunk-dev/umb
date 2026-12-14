package com.umbra.browser.lock

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umbra.browser.R

enum class LockStep { IDLE, SET_NEW, CONFIRM, VERIFY_OFF, VERIFY_CHANGE }

class LockFlow(private val store: LockStore, private val onChanged: () -> Unit) {
    var step by mutableStateOf(LockStep.IDLE)
        private set
    var pin by mutableStateOf("")
    var message by mutableStateOf<Int?>(null)
        private set
    private var first = ""

    fun toggle(want: Boolean) {
        message = null
        step = if (want) LockStep.SET_NEW else LockStep.VERIFY_OFF
    }

    fun changePin() {
        message = null
        step = LockStep.VERIFY_CHANGE
    }

    fun cancel() = reset(null)

    fun submit() = when (step) {
        LockStep.SET_NEW -> choose()
        LockStep.CONFIRM -> confirm()
        LockStep.VERIFY_OFF -> check(true)
        LockStep.VERIFY_CHANGE -> check(false)
        LockStep.IDLE -> Unit
    }

    private fun choose() {
        if (!LockOps.validPin(pin)) return
        first = pin
        pin = ""
        step = LockStep.CONFIRM
    }

    private fun confirm() {
        if (pin == first && store.setPin(pin)) return reset(R.string.lock_saved)
        first = ""
        pin = ""
        message = R.string.lock_mismatch
        step = LockStep.SET_NEW
    }

    private fun check(off: Boolean) {
        when (store.verify(pin, SystemClock.elapsedRealtime())) {
            LockStore.Result.OK -> if (off) disable() else again()
            LockStore.Result.WRONG -> fail(R.string.lock_wrong)
            LockStore.Result.WAIT -> fail(R.string.lock_wait_short)
        }
    }

    private fun disable() {
        store.clear()
        LockGate.disabled()
        reset(R.string.lock_removed)
    }

    private fun again() {
        pin = ""
        message = R.string.lock_new_prompt
        step = LockStep.SET_NEW
    }

    private fun fail(text: Int) {
        pin = ""
        message = text
    }

    private fun reset(done: Int?) {
        step = LockStep.IDLE
        pin = ""
        first = ""
        message = done
        onChanged()
    }
}
