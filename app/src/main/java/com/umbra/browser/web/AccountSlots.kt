package com.umbra.browser.web

import android.content.Context

internal class AccountSlots(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("umbra_slots", Context.MODE_PRIVATE)

    fun current(siteKey: String): Int = prefs.getInt(PREFIX + siteKey, 0).coerceIn(0, COUNT - 1)

    fun choose(siteKey: String, slot: Int): Boolean {
        if (slot !in 0 until COUNT) return false
        if (slot > 0 && !SiteProfile.supported()) return false
        prefs.edit().putInt(PREFIX + siteKey, slot).apply()
        return true
    }

    fun reset(siteKey: String) {
        prefs.edit().remove(PREFIX + siteKey).apply()
    }

    companion object {
        const val COUNT = 3
        private const val PREFIX = "slot:"

        fun profileKey(siteKey: String, slot: Int): String = if (slot == 0) siteKey else "$siteKey#slot${slot + 1}"
    }
}
