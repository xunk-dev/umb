package com.zerox00.browser.replay

import android.content.SharedPreferences

internal class FakePrefs : SharedPreferences {
    val map = mutableMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = map

    override fun getString(key: String?, defValue: String?): String? = map[key.orEmpty()] as? String ?: defValue

    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues

    override fun getInt(key: String?, defValue: Int): Int = map[key.orEmpty()] as? Int ?: defValue

    override fun getLong(key: String?, defValue: Long): Long = map[key.orEmpty()] as? Long ?: defValue

    override fun getFloat(key: String?, defValue: Float): Float = map[key.orEmpty()] as? Float ?: defValue

    override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key.orEmpty()] as? Boolean ?: defValue

    override fun contains(key: String?): Boolean = map.containsKey(key.orEmpty())

    override fun edit(): SharedPreferences.Editor = FakeEditor(map)

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
}

internal class FakeEditor(private val target: MutableMap<String, Any?>) : SharedPreferences.Editor {
    private val ops = mutableListOf<() -> Unit>()

    private fun queue(op: () -> Unit): SharedPreferences.Editor {
        ops += op
        return this
    }

    override fun putString(key: String?, value: String?) = queue { target[key.orEmpty()] = value }

    override fun putStringSet(key: String?, values: MutableSet<String>?) = queue { target[key.orEmpty()] = values }

    override fun putInt(key: String?, value: Int) = queue { target[key.orEmpty()] = value }

    override fun putLong(key: String?, value: Long) = queue { target[key.orEmpty()] = value }

    override fun putFloat(key: String?, value: Float) = queue { target[key.orEmpty()] = value }

    override fun putBoolean(key: String?, value: Boolean) = queue { target[key.orEmpty()] = value }

    override fun remove(key: String?) = queue { target.remove(key.orEmpty()) }

    override fun clear() = queue { target.clear() }

    override fun commit(): Boolean {
        apply()
        return true
    }

    override fun apply() {
        ops.forEach { it() }
        ops.clear()
    }
}
