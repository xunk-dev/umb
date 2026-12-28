package com.zerox00.browser.replay

import org.json.JSONException
import org.json.JSONObject

internal object ReplayRule {
    private val KINDS = setOf("eq", "ne", "has")
    private val COMMON = listOf("error", "status", "success", "ok", "message")
    private const val MAX = 200

    fun clean(raw: JSONObject?): JSONObject? {
        val kind = raw?.optString("k").orEmpty()
        val path = raw?.optString("p").orEmpty().trim().take(MAX)
        val value = raw?.optString("v").orEmpty().take(MAX)
        if (kind !in KINDS || value.isEmpty() || (kind != "has" && path.isEmpty())) return null
        val out = JSONObject().put("k", kind).put("v", value)
        return if (kind == "has") out else out.put("p", path)
    }

    fun suggest(preview: String): JSONObject? {
        val json = try {
            JSONObject(preview)
        } catch (e: JSONException) {
            return null
        }
        val key = COMMON.firstOrNull { plain(json.opt(it)) } ?: return null
        return clean(JSONObject().put("k", "eq").put("p", key).put("v", json.get(key).toString()))
    }

    private fun plain(value: Any?): Boolean = value is Boolean || value is Number || (value is String && value.length <= MAX)
}
