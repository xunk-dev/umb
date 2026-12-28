package com.zerox00.browser

import android.content.Context

internal data class OpenEntry(val id: String, val slot: Int, val name: String, val account: String) {
    val key: String get() = "$id#$slot"
}

internal object OpenOps {
    fun filter(entries: List<OpenEntry>, query: String): List<OpenEntry> {
        val needle = query.trim()
        if (needle.isEmpty()) return entries
        return entries.filter { it.name.contains(needle, ignoreCase = true) || it.account.contains(needle, ignoreCase = true) }
    }

    fun ordered(entries: List<OpenEntry>, pinned: Set<String>): List<OpenEntry> =
        entries.sortedByDescending { it.key in pinned }

    fun unpinned(entries: List<OpenEntry>, pinned: Set<String>): List<OpenEntry> =
        entries.filter { it.key !in pinned }

    fun groups(entries: List<OpenEntry>, pinned: Set<String>): List<List<OpenEntry>> =
        ordered(entries, pinned).groupBy { it.id }.values.map { group -> group.sortedBy { it.slot } }

    fun toggle(pinned: Set<String>, key: String): Set<String> =
        if (key in pinned) pinned - key else pinned + key

    fun encode(pinned: Set<String>): String = pinned.sorted().joinToString("\n")

    fun decode(text: String): Set<String> = text.split("\n").filter { it.isNotEmpty() }.toSet()
}

internal class PinStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pinned_accounts", Context.MODE_PRIVATE)

    fun load(): Set<String> = OpenOps.decode(prefs.getString("keys", "").orEmpty())

    fun save(keys: Set<String>) {
        prefs.edit().putString("keys", OpenOps.encode(keys)).apply()
    }
}
