package com.zerox00.browser

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zerox00.browser.designsystem.theme.ThemeMode

object ThemeChoice {
    private const val PREFS = "zerox_theme"
    private const val KEY = "mode"
    private var loaded = false

    var mode by mutableStateOf(ThemeMode.DARK)
        private set

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        mode = ThemeMode.of(prefs(context).getString(KEY, null))
    }

    fun set(context: Context, value: ThemeMode) {
        prefs(context).edit().putString(KEY, value.key).apply()
        loaded = true
        mode = value
    }

    fun darkNow(context: Context): Boolean {
        load(context)
        return mode.dark(isNight(context))
    }

    private fun isNight(context: Context): Boolean {
        val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return night == Configuration.UI_MODE_NIGHT_YES
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
