package com.umbra.browser.floating

import com.umbra.browser.designsystem.components.MicPlacement

object FloatOps {
    const val MIN_SIZE = 42
    const val MAX_SIZE = 78
    const val DEFAULT_SIZE = 54
    const val SIZE_STEP = 6
    const val MIN_ALPHA = 30
    const val MAX_ALPHA = 100
    const val ALPHA_STEP = 10

    fun stepSize(prefs: FloatPrefs, delta: Int): FloatPrefs =
        prefs.copy(sizeDp = (prefs.sizeDp + delta).coerceIn(MIN_SIZE, MAX_SIZE))

    fun stepAlpha(prefs: FloatPrefs, delta: Int): FloatPrefs =
        prefs.copy(alphaPct = (prefs.alphaPct + delta).coerceIn(MIN_ALPHA, MAX_ALPHA))

    fun moved(prefs: FloatPrefs, fx: Float, fy: Float): FloatPrefs =
        prefs.copy(fx = fx.coerceIn(0f, 1f), fy = fy.coerceIn(0f, 1f))

    fun resetPosition(prefs: FloatPrefs): FloatPrefs =
        prefs.copy(fx = MicPlacement.UNSET, fy = MicPlacement.UNSET)

    fun sanitize(prefs: FloatPrefs): FloatPrefs = prefs.copy(
        sizeDp = prefs.sizeDp.coerceIn(MIN_SIZE, MAX_SIZE),
        alphaPct = prefs.alphaPct.coerceIn(MIN_ALPHA, MAX_ALPHA),
        fx = if (prefs.fx < 0f) MicPlacement.UNSET else prefs.fx.coerceAtMost(1f),
        fy = if (prefs.fy < 0f) MicPlacement.UNSET else prefs.fy.coerceAtMost(1f),
    )
}
