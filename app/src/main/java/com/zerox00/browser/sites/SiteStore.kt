package com.zerox00.browser.sites

import android.content.Context
import com.zerox00.browser.CorruptBackup
import com.zerox00.browser.ghost.GhostStore
import com.zerox00.browser.web.AccountSlots

class SiteStore(private val context: Context) {
    private val files = context.filesDir
    private val prefs = context.getSharedPreferences("zerox_sites", Context.MODE_PRIVATE)

    fun load(): List<Site> {
        val text = prefs.getString(KEY_LIST, null) ?: return seed()
        SiteJson.decode(text)?.let { return current(migrated(it)) }
        CorruptBackup.keep(prefs, KEY_BACKUP, text)
        return seed()
    }

    private fun current(list: List<Site>): List<Site> {
        val next = SiteFixes.builtIns(list)
        if (list.any { it.key.isEmpty() }) handOver(list)
        if (next != list) save(next)
        return next
    }

    private fun handOver(list: List<Site>) {
        val ghost = GhostStore(context)
        val choice = ghost.siteChoice("")
        if (choice.isNotEmpty()) {
            list.filter { it.key.isEmpty() }.forEach { ghost.chooseForSite(it.id, choice) }
            ghost.chooseForSite("", "")
        }
        AccountSlots(context).reset("")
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
