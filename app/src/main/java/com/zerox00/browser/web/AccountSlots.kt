package com.zerox00.browser.web

import android.content.Context

internal class AccountSlots(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zerox_slots", Context.MODE_PRIVATE)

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

    fun name(siteKey: String, slot: Int): String? = prefs.getString(NAME_PREFIX + profileKey(siteKey, slot), null)

    fun setName(siteKey: String, slot: Int, name: String?) {
        val key = NAME_PREFIX + profileKey(siteKey, slot)
        val clean = name?.trim()?.take(NAME_MAX)
        if (clean.isNullOrEmpty()) prefs.edit().remove(key).apply() else prefs.edit().putString(key, clean).apply()
    }

    companion object {
        const val COUNT = 3
        const val NAME_MAX = 24
        private const val PREFIX = "slot:"
        private const val NAME_PREFIX = "name:"

        fun profileKey(siteKey: String, slot: Int): String = if (slot == 0) siteKey else "$siteKey#slot${slot + 1}"
    }
}
