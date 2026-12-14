package com.umbra.browser.camera

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CameraState(private val store: CameraStore) {
    var entries by mutableStateOf(store.entries())
        private set
    var entry by mutableStateOf(store.entry())
        private set
    var enabled by mutableStateOf(store.enabled())
        private set
    var look by mutableStateOf(store.look())
        private set

    suspend fun import(uri: Uri): CameraImport {
        val result = withContext(Dispatchers.IO) { store.import(uri) }
        reload()
        return result
    }

    suspend fun frame(target: CameraEntry? = entry, turn: Int = 0): Bitmap? {
        val shown = target ?: return null
        return withContext(Dispatchers.IO) { CameraPreview.frame(store, shown, turn) }
    }

    suspend fun duration(target: CameraEntry): Long = withContext(Dispatchers.IO) { CameraPreview.durationMs(store, target) }

    fun switch(value: Boolean) {
        store.setEnabled(value)
        reload()
    }

    fun adjust(value: CameraLook) {
        store.setLook(value)
        reload()
    }

    fun select(id: String) {
        store.select(id)
        reload()
    }

    fun remove(id: String) {
        store.remove(id)
        reload()
    }

    private fun reload() {
        entries = store.entries()
        entry = store.entry()
        enabled = store.enabled()
        look = store.look()
    }
}
