package com.zerox00.browser.ghost

import android.content.Context

class GhostTemplates(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zerox_ghost", Context.MODE_PRIVATE)

    fun all(): List<Pair<String, GhostProfile>> = prefs.all
        .filterKeys { it.startsWith(PREFIX) }
        .mapNotNull { (key, value) ->
            (value as? String)?.let { GhostJson.decode(it) }?.let { key.removePrefix(PREFIX) to it.profile }
        }
        .sortedBy { it.first }

    fun save(name: String, profile: GhostProfile): Boolean {
        val known = all().map { it.first }
        if (name !in known && known.size >= MAX) return false
        prefs.edit()
            .putString(PREFIX + name, GhostJson.encode(GhostBackup(profile, emptyMap())))
            .putLong(GhostStore.REV, nextRevision())
            .apply()
        return true
    }

    fun delete(name: String) {
        val edit = prefs.edit().remove(PREFIX + name)
        prefs.all
            .filter { it.key.startsWith(GhostStore.SITE) && it.value == GhostSiteProfile.TEMPLATE + name }
            .forEach { edit.remove(it.key) }
        edit.putLong(GhostStore.REV, nextRevision()).apply()
    }

    private fun nextRevision(): Long = prefs.getLong(GhostStore.REV, 0L) + 1

    private companion object {
        const val PREFIX = "tpl_"
        const val MAX = 8
    }
}
