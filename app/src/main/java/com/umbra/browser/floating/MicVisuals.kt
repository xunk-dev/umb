package com.umbra.browser.floating

import com.umbra.browser.R
import com.umbra.browser.designsystem.components.MicVisual
import com.umbra.browser.web.MicState

object MicVisuals {
    const val SETTLE_MS = 2500L

    fun of(state: MicState, settled: Boolean): MicVisual {
        if (settled) return MicVisual.READY
        return when (state) {
            MicState.IDLE -> MicVisual.READY
            MicState.OPEN, MicState.PLAYING -> MicVisual.RECORDING
            MicState.ENDED -> MicVisual.SENT
            MicState.FAILED -> MicVisual.FAILED
        }
    }

    fun label(visual: MicVisual): Int = when (visual) {
        MicVisual.READY -> R.string.float_state_ready
        MicVisual.RECORDING -> R.string.float_state_recording
        MicVisual.SENT -> R.string.float_state_sent
        MicVisual.FAILED -> R.string.float_state_failed
    }
}
