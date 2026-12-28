package com.zerox00.browser

import android.content.SharedPreferences

object CorruptBackup {
    private const val KEEP = 3

    fun keep(prefs: SharedPreferences, prefix: String, text: String) {
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith(prefix) }.sorted().dropLast(KEEP - 1).forEach { editor.remove(it) }
        editor.putString(prefix + System.currentTimeMillis(), text).apply()
    }
}
