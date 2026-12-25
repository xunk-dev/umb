package com.zerox00.browser.downloads

import android.content.Context
import android.content.SharedPreferences

class DownloadStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zerox_downloads", Context.MODE_PRIVATE)

    fun list(): List<DownloadEntry> = prefs.getString(KEY, null)?.let(DownloadJson::decode).orEmpty()

    fun watch(changed: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> changed() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun settleStale() = save(DownloadOps.settle(list()))

    @Synchronized
    fun begin(name: String, site: String, mime: String): String {
        val now = System.currentTimeMillis()
        val id = DownloadOps.newId(now, list().map { it.id }.toSet())
        save(DownloadOps.start(list(), DownloadEntry(id, name, site, mime, now, DownloadStatus.RUNNING)))
        return id
    }

    @Synchronized
    fun end(id: String, done: Boolean, size: Long, uri: String) = save(DownloadOps.finish(list(), id, done, size, uri))

    @Synchronized
    fun remove(id: String) = save(DownloadOps.remove(list(), id))

    @Synchronized
    fun clearFinished() = save(DownloadOps.clearFinished(list()))

    private fun save(items: List<DownloadEntry>) {
        prefs.edit().putString(KEY, DownloadJson.encode(items)).apply()
    }

    private companion object {
        const val KEY = "list"
    }
}
