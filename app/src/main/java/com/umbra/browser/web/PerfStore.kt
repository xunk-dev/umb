package com.umbra.browser.web

import android.content.Context

class PerfStore(context: Context) {
    private val prefs = context.getSharedPreferences("umbra_perf", Context.MODE_PRIVATE)

    fun record(siteId: String, millis: Long) {
        prefs.edit().putLong("open_$siteId", millis).apply()
    }

    fun lastOpen(siteId: String): Long? =
        if (prefs.contains("open_$siteId")) prefs.getLong("open_$siteId", 0L) else null
}
