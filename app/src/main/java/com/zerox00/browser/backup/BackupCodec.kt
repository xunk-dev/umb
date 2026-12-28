package com.zerox00.browser.backup

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object BackupCodec {
    const val FORMAT = "0x00-backup"
    const val VERSION = 1
    private const val MAX_KEYS = 5000
    private const val MAX_TEXT = 1_000_000

    val PREFS = listOf(
        "zerox_sites", "zerox_theme", "zerox_ghost", "zerox_replay", "zerox_notify", "zerox_sounds", "vpn", "zerox_slots", "pinned_accounts",
    )

    private val RETIRED = setOf("zerox_float", "zerox_perf")

    fun skip(key: String): Boolean = key.contains("corrupt")

    fun encode(all: Map<String, Map<String, Any?>>): String {
        val prefs = JSONObject()
        all.forEach { (name, values) ->
            val block = JSONObject()
            values.forEach { (key, value) -> if (!skip(key)) wrap(value)?.let { block.put(key, it) } }
            prefs.put(name, block)
        }
        return JSONObject().put("format", FORMAT).put("version", VERSION).put("prefs", prefs).toString()
    }

    fun decode(text: String): Map<String, Map<String, Any>>? = try {
        val root = JSONObject(text)
        if (root.optString("format") != FORMAT || root.optInt("version") != VERSION) null else readPrefs(root.getJSONObject("prefs"))
    } catch (e: JSONException) {
        null
    }

    private fun readPrefs(prefs: JSONObject): Map<String, Map<String, Any>>? {
        val result = LinkedHashMap<String, Map<String, Any>>()
        var count = 0
        for (name in prefs.keys()) {
            if (name in RETIRED) continue
            if (name !in PREFS) return null
            val block = prefs.getJSONObject(name)
            val values = LinkedHashMap<String, Any>()
            for (key in block.keys()) {
                if (++count > MAX_KEYS) return null
                values[key] = unwrap(block.getJSONObject(key)) ?: return null
            }
            result[name] = values
        }
        return result
    }

    private fun wrap(value: Any?): JSONObject? = when (value) {
        is String -> JSONObject().put("t", "s").put("v", value)
        is Boolean -> JSONObject().put("t", "b").put("v", value)
        is Int -> JSONObject().put("t", "i").put("v", value)
        is Long -> JSONObject().put("t", "l").put("v", value)
        is Float -> JSONObject().put("t", "f").put("v", value.toDouble())
        is Set<*> -> JSONObject().put("t", "ss").put("v", JSONArray(value.filterIsInstance<String>()))
        else -> null
    }

    private fun unwrap(node: JSONObject): Any? = when (node.optString("t")) {
        "s" -> node.getString("v").takeIf { it.length <= MAX_TEXT }
        "b" -> node.getBoolean("v")
        "i" -> node.getInt("v")
        "l" -> node.getLong("v")
        "f" -> node.getDouble("v").toFloat()
        "ss" -> strings(node.getJSONArray("v"))
        else -> null
    }

    private fun strings(array: JSONArray): Set<String>? {
        val out = LinkedHashSet<String>()
        for (i in 0 until array.length()) {
            val item = array.getString(i)
            if (item.length > MAX_TEXT) return null
            out += item
        }
        return out
    }
}
