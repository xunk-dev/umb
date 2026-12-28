package com.zerox00.browser.web

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.ConcurrentHashMap

internal object SiteSeen {
    private const val MAX_HOSTS = 200

    var deep by mutableStateOf(true)

    class Record {
        val reads: MutableSet<String> = ConcurrentHashMap.newKeySet()
        val hosts = ConcurrentHashMap<String, Boolean>()
        @Volatile var mic = false
        @Volatile var camera = false
    }

    private val records = ConcurrentHashMap<String, Record>()

    fun of(siteId: String): Record = records.getOrPut(siteId) { Record() }

    fun watcher(context: Context): String =
        if (deep) "\n" + context.assets.open("zerox/seen.js").bufferedReader().use { it.readText() } else ""

    fun asked(siteTag: Any?, event: MicEvent) {
        val id = siteTag?.toString() ?: return
        if (event == MicEvent.OPEN) of(id).mic = true
        if (event == MicEvent.CAM_OPEN) of(id).camera = true
    }

    fun forget(siteId: String) {
        records.remove(siteId)
    }

    fun forgetAll() = records.clear()

    fun request(siteId: String, host: String?, blocked: Boolean) {
        if (host.isNullOrEmpty()) return
        val hosts = of(siteId).hosts
        if (hosts.size < MAX_HOSTS || hosts.containsKey(host)) hosts[host] = blocked || hosts[host] == true
    }
}
