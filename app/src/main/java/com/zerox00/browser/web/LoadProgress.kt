package com.zerox00.browser.web

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

class LoadProgress {
    var percent by mutableIntStateOf(FULL)
        private set

    val active: Boolean get() = percent < FULL

    fun update(value: Int) {
        percent = value.coerceIn(0, FULL)
    }

    private companion object {
        const val FULL = 100
    }
}
