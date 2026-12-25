package com.zerox00.browser.backup

import android.content.Context

internal object BackupPrefs {
    fun dump(context: Context): Map<String, Map<String, Any?>> = BackupCodec.PREFS.associateWith { name ->
        context.getSharedPreferences(name, Context.MODE_PRIVATE).all.filterKeys { !BackupCodec.skip(it) }
    }

    fun apply(context: Context, data: Map<String, Map<String, Any>>): Boolean {
        for ((name, values) in data) {
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
            values.forEach { (key, value) -> put(editor, key, value) }
            if (!editor.commit()) return false
        }
        return true
    }

    private fun put(editor: android.content.SharedPreferences.Editor, key: String, value: Any) {
        when (value) {
            is String -> editor.putString(key, value)
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Float -> editor.putFloat(key, value)
            is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
        }
    }
}
