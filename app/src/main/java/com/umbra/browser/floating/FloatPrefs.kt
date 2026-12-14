package com.umbra.browser.floating

import com.umbra.browser.designsystem.components.MicPlacement

data class FloatPrefs(
    val sizeDp: Int = FloatOps.DEFAULT_SIZE,
    val alphaPct: Int = FloatOps.MAX_ALPHA,
    val fx: Float = MicPlacement.UNSET,
    val fy: Float = MicPlacement.UNSET,
) {
    val alpha: Float get() = alphaPct / 100f
}
