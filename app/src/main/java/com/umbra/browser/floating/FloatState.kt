package com.umbra.browser.floating

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class FloatState(private val store: FloatStore) {
    var prefs by mutableStateOf(store.load())
        private set

    fun stepSize(delta: Int) = update { FloatOps.stepSize(it, delta) }

    fun stepAlpha(delta: Int) = update { FloatOps.stepAlpha(it, delta) }

    fun moved(fx: Float, fy: Float) = update { FloatOps.moved(it, fx, fy) }

    fun resetPosition() = update { FloatOps.resetPosition(it) }

    private fun update(change: (FloatPrefs) -> FloatPrefs) {
        prefs = change(prefs)
        store.save(prefs)
    }
}
