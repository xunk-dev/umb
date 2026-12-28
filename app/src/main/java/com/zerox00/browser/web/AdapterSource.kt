package com.zerox00.browser.web

import android.content.Context
import java.io.File
import java.io.IOException
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal object AdapterSource {
    private const val ASSET = "zerox/adapters.json"
    private const val SAVED = "adapters.json"

    fun best(context: Context): JSONObject? {
        val bundled = parse(readOrNull { context.assets.open(ASSET).bufferedReader().use { it.readText() } })
        val saved = parse(readOrNull { saved(context).readText() })
        if (saved == null) return bundled
        if (bundled == null) return saved
        return if (newer(saved.optInt("version"), bundled.optInt("version"))) saved else bundled
    }

    fun saved(context: Context): File = File(context.filesDir, SAVED)

    fun newer(candidate: Int, current: Int): Boolean = candidate > current

    fun parse(text: String?): JSONObject? {
        if (text == null) return null
        return try {
            JSONObject(text).takeIf { valid(it) }
        } catch (e: JSONException) {
            null
        }
    }

    private fun valid(root: JSONObject): Boolean {
        val list = root.optJSONArray("adapters") ?: return false
        if (root.optJSONObject("discovery") == null) return false
        if (root.optInt("version") <= 0 || list.length() == 0) return false
        return (0 until list.length()).all { validEntry(list.optJSONObject(it)) }
    }

    private fun validEntry(entry: JSONObject?): Boolean {
        if (entry == null || entry.optString("key").isEmpty()) return false
        return strings(entry.optJSONArray("mic")) && strings(entry.optJSONArray("send"))
    }

    private fun strings(list: JSONArray?): Boolean =
        list != null && (0 until list.length()).all { list.opt(it) is String }

    private fun readOrNull(read: () -> String): String? = try {
        read()
    } catch (e: IOException) {
        null
    }
}
