package com.zerox00.browser.lock

import android.annotation.SuppressLint
import android.view.KeyEvent
import androidx.activity.ComponentActivity

private val PASSED_KEYS = setOf(
    KeyEvent.KEYCODE_BACK,
    KeyEvent.KEYCODE_VOLUME_UP,
    KeyEvent.KEYCODE_VOLUME_DOWN,
    KeyEvent.KEYCODE_VOLUME_MUTE,
)

open class LockedActivity : ComponentActivity() {
    protected open fun onCovered() = dropKeyboard()

    override fun onStart() {
        super.onStart()
        LockGate.started(this)
        LockGate.secure(this)
        if (LockGate.locked) onCovered()
    }

    override fun onStop() {
        LockGate.stopped()
        super.onStop()
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        (LockGate.locked && event.keyCode !in PASSED_KEYS) || super.dispatchKeyEvent(event)
}
