package com.zerox00.browser.web

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal object RecordPrefs {
    var auto by mutableStateOf(false)
        private set
    var callButton by mutableStateOf(true)
        private set
    var videoButton by mutableStateOf(true)
        private set

    var gallery by mutableStateOf(false)
        private set

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("record", Context.MODE_PRIVATE)

    fun load(context: Context) {
        val saved = prefs(context)
        auto = saved.getBoolean("auto", false)
        callButton = saved.getBoolean("call", true)
        gallery = saved.getBoolean("gallery", false)
        videoButton = saved.getBoolean("video", true)
    }

    fun set(context: Context, key: String, value: Boolean) {
        prefs(context).edit().putBoolean(key, value).apply()
        load(context)
    }
}
