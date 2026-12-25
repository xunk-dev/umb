package com.zerox00.browser.web

import android.content.Context

internal object OldSharedData {
    private const val DONE = "shared_key_cleared"

    fun clearOnce(context: Context) {
        val prefs = context.getSharedPreferences("zerox_cleanup", Context.MODE_PRIVATE)
        if (prefs.getBoolean(DONE, false) || !SiteProfile.supported()) return
        SiteCleanup.clearProfiles("")
        prefs.edit().putBoolean(DONE, true).apply()
    }
}
