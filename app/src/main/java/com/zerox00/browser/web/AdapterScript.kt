package com.zerox00.browser.web

import android.content.Context

internal object AdapterScript {
    @Volatile
    private var cached: String? = null

    fun prefix(context: Context, key: String): String {
        val json = cached ?: read(context).also { cached = it }
        return if (json.isEmpty()) "" else prefixOf(json, key)
    }

    fun reset() {
        cached = null
    }

    fun prefixOf(json: String, key: String): String =
        "window.__mxAdapters=$json;window.__mxSite=${quote(key)};\n"

    fun quote(text: String): String = buildString {
        append('"')
        text.forEach { c ->
            when {
                c == '"' -> append("\\\"")
                c == '\\' -> append("\\\\")
                c < ' ' || c == '\u2028' || c == '\u2029' -> append("\\u%04x".format(java.util.Locale.ROOT, c.code))
                else -> append(c)
            }
        }
        append('"')
    }

    private fun read(context: Context): String =
        AdapterSource.best(context)?.toString() ?: ""
}
