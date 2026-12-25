package com.zerox00.browser.camera

import kotlinx.coroutines.ensureActive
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
    var look by mutableStateOf(store.look())
        private set

    suspend fun import(uri: Uri): CameraImport = withContext(Dispatchers.IO) {
        store.import(uri) { ensureActive() }
    }

    suspend fun warnings(target: CameraEntry): List<CameraWarning> =
        withContext(Dispatchers.IO) { CameraPreview.warnings(store, target) }

    suspend fun frame(target: CameraEntry? = entry, turn: Int = 0): Bitmap? {
        val shown = target ?: return null
        return withContext(Dispatchers.IO) { CameraPreview.frame(store, shown, turn) }
    }

    fun path(target: CameraEntry): String? = store.path(target)

    suspend fun duration(target: CameraEntry): Long = withContext(Dispatchers.IO) { CameraPreview.durationMs(store, target) }

    fun adjust(value: CameraLook) {
        store.setLook(value)
        reload()
    }

    fun select(id: String) {
        store.select(id)
        reload()
    }

    fun remove(id: String): CameraRemoved? {
        val removed = store.remove(id)
        reload()
        return removed
    }

    fun restore(removed: CameraRemoved): Boolean {
        val done = store.restore(removed)
        reload()
        return done
    }

    fun forget() = store.forget()

    fun rename(id: String, name: String) {
        store.rename(id, name)
        reload()
    }

    fun move(id: String, delta: Int) {
        store.move(id, delta)
        reload()
    }

    fun reload() {
        entries = store.entries()
        entry = store.entry()
        look = store.look()
    }
}
