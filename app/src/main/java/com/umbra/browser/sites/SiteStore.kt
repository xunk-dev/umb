package com.umbra.browser.sites

import android.content.Context
import com.umbra.browser.CorruptBackup

class SiteStore(context: Context) {
    private val files = context.filesDir
    private val prefs = context.getSharedPreferences("umbra_sites", Context.MODE_PRIVATE)

    fun load(): List<Site> {
        val text = prefs.getString(KEY_LIST, null) ?: return seed()
        SiteJson.decode(text)?.let { return migrated(it) }
        CorruptBackup.keep(prefs, KEY_BACKUP, text)
        return seed()
    }

    private fun migrated(list: List<Site>): List<Site> {
        val from = prefs.getInt(KEY_FIX, 0)
        if (from >= SiteFixes.VERSION) return list
        val fixed = SiteFixes.apply(list, from)
        save(fixed)
        prefs.edit().putInt(KEY_FIX, SiteFixes.VERSION).apply()
        return fixed
    }

    fun save(list: List<Site>) {
        IconStore.prune(files, list)
        prefs.edit().putString(KEY_LIST, SiteJson.encode(list)).apply()
    }

    fun find(id: String): Site? = load().firstOrNull { it.id == id }

    private fun seed(): List<Site> {
        val defaults = SiteDefaults.all()
        save(defaults)
        prefs.edit().putInt(KEY_FIX, SiteFixes.VERSION).apply()
        return defaults
    }

    private companion object {
        const val KEY_LIST = "list"
        const val KEY_BACKUP = "list_corrupt_"
        const val KEY_FIX = "fix"
    }
}
