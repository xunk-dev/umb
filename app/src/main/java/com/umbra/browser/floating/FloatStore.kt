package com.umbra.browser.floating

import android.content.Context
import com.umbra.browser.designsystem.components.MicPlacement

class FloatStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("umbra_float", Context.MODE_PRIVATE)

    fun load(): FloatPrefs = FloatOps.sanitize(
        FloatPrefs(
            sizeDp = prefs.getInt(KEY_SIZE, FloatOps.DEFAULT_SIZE),
            alphaPct = prefs.getInt(KEY_ALPHA, FloatOps.MAX_ALPHA),
            fx = prefs.getFloat(KEY_X, MicPlacement.UNSET),
            fy = prefs.getFloat(KEY_Y, MicPlacement.UNSET),
        ),
    )

    fun save(value: FloatPrefs) {
        prefs.edit()
            .putInt(KEY_SIZE, value.sizeDp)
            .putInt(KEY_ALPHA, value.alphaPct)
            .putFloat(KEY_X, value.fx)
            .putFloat(KEY_Y, value.fy)
            .apply()
    }

    private companion object {
        const val KEY_SIZE = "size"
        const val KEY_ALPHA = "alpha"
        const val KEY_X = "x"
        const val KEY_Y = "y"
    }
}
