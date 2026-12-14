package com.umbra.browser.sound

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SoundsState(private val store: SoundStore) {
    var items by mutableStateOf(store.list())
        private set
    var activeId by mutableStateOf(store.activeId())
        private set
    var waves by mutableStateOf<Map<String, FloatArray>>(emptyMap())
        private set

    suspend fun import(uri: Uri): ImportResult {
        val result = withContext(Dispatchers.IO) { store.import(uri) }
        reload()
        return result
    }

    suspend fun fillDurations() {
        withContext(Dispatchers.IO) { store.fillDurations() }
        reload()
    }

    suspend fun fillWaves() {
        for (entry in items.sortedByDescending { it.id == activeId }) {
            if (waves.containsKey(entry.id)) continue
            val found = withContext(Dispatchers.IO) { store.wave(entry.id) } ?: continue
            waves = waves + (entry.id to found)
        }
    }

    fun setTrim(id: String, startMs: Long, endMs: Long) = change { store.setTrim(id, startMs, endMs) }

    fun path(id: String): String = store.path(id)

    fun activate(id: String) = change { store.setActive(id) }

    fun rename(id: String, name: String) = change { store.rename(id, name) }

    fun setGain(id: String, value: Int) = change { store.setGain(id, value) }

    fun delete(id: String) = change { store.delete(id) }

    private fun change(action: () -> Unit) {
        action()
        reload()
    }

    private fun reload() {
        items = store.list()
        activeId = store.activeId()
    }
}
