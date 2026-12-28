package com.zerox00.browser.lock

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zerox00.browser.R

enum class LockStep { IDLE, SET_NEW, CONFIRM, VERIFY_OFF, VERIFY_CHANGE, VERIFY_DELAY, VERIFY_CAPTURE }

class LockFlow(private val store: LockStore, private val onChanged: () -> Unit) {
    var step by mutableStateOf(LockStep.IDLE)
        private set
    var pin by mutableStateOf("")
    var message by mutableStateOf<Int?>(null)
        private set
    var sealed by mutableStateOf(false)
        private set
    var misses by mutableStateOf(0)
        private set
    private var first = ""
    private var wanted = 0L

    fun autoLength(): Int? = when (step) {
        LockStep.CONFIRM -> first.length
        LockStep.VERIFY_OFF, LockStep.VERIFY_CHANGE, LockStep.VERIFY_DELAY, LockStep.VERIFY_CAPTURE -> store.pinLength()
        LockStep.SET_NEW, LockStep.IDLE -> null
    }

    fun toggle(want: Boolean) {
        message = null
        step = if (want) LockStep.SET_NEW else LockStep.VERIFY_OFF
    }

    fun changePin() {
        message = null
        step = LockStep.VERIFY_CHANGE
    }

    fun delay(value: Long): Boolean {
        if (value <= store.delayMs()) {
            store.setDelay(value)
            return true
        }
        wanted = value
        message = null
        step = LockStep.VERIFY_DELAY
        return false
    }

    fun capture(allow: Boolean) {
        message = null
        if (LockOps.needsPin(allow, store.enabled())) {
            step = LockStep.VERIFY_CAPTURE
        } else {
            store.setCaptureBlocked(!allow)
            onChanged()
        }
    }

    fun cancel() = reset(null)

    fun finish() {
        if (sealed) reset(R.string.lock_saved)
    }

    fun submit() = if (sealed) Unit else when (step) {
        LockStep.SET_NEW -> choose()
        LockStep.CONFIRM -> confirm()
        LockStep.VERIFY_OFF, LockStep.VERIFY_CHANGE, LockStep.VERIFY_DELAY, LockStep.VERIFY_CAPTURE -> check()
        LockStep.IDLE -> Unit
    }

    private fun choose() {
        if (!LockOps.validPin(pin)) return
        first = pin
        pin = ""
        step = LockStep.CONFIRM
    }

    private fun confirm() {
        if (pin == first && store.setPin(pin)) {
            sealed = true
            onChanged()
            return
        }
        misses++
        first = ""
        pin = ""
        message = R.string.lock_mismatch
        step = LockStep.SET_NEW
    }

    private fun check() {
        if (pin.length < LockOps.MIN_LEN) return
        when (store.verify(pin, SystemClock.elapsedRealtime())) {
            LockStore.Result.OK -> passed()
            LockStore.Result.WRONG -> fail(R.string.lock_wrong)
            LockStore.Result.WAIT -> fail(R.string.lock_wait_short)
        }
    }

    private fun passed() = when (step) {
        LockStep.VERIFY_OFF -> disable()
        LockStep.VERIFY_DELAY -> {
            store.setDelay(wanted)
            reset(null)
        }
        LockStep.VERIFY_CAPTURE -> {
            store.setCaptureBlocked(false)
            reset(null)
        }
        else -> again()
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
        misses++
        message = text
    }

    private fun reset(done: Int?) {
        sealed = false
        step = LockStep.IDLE
        pin = ""
        first = ""
        message = done
        onChanged()
    }
}
