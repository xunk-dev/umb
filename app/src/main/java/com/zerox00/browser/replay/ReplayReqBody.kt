package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

internal object ReplayReqBody {
    fun clean(kind: String, body: String, binds: MutableList<JSONObject>): String = when (kind) {
        "json" -> json(body, binds)
        "form" -> form(body, binds)
        "multi" -> multi(body, binds)
        else -> body
    }

    fun valid(kind: String, body: String): Boolean = when (kind) {
        "json" -> container(body) != null
        "multi" -> (container(body) as? JSONArray) != null
        else -> kind == "form" || kind == "text"
    }

    private fun container(body: String): Any? = try {
        JSONTokener(body).nextValue().takeIf { it is JSONObject || it is JSONArray }
    } catch (e: JSONException) {
        null
    }

    private fun json(body: String, binds: MutableList<JSONObject>): String {
        val root = container(body) ?: return body
        return if (redact(root, "", binds)) root.toString() else body
    }

    private fun redact(node: Any?, path: String, binds: MutableList<JSONObject>): Boolean {
        var changed = false
        for (key in keysOf(node)) {
            val value = child(node, key)
            val at = if (path.isEmpty()) key else "$path.$key"
            if (value is JSONObject || value is JSONArray) {
                if (redact(value, at, binds)) changed = true
            } else if (ReplayReqClean.risky(key, value)) {
                clear(node, key)
                ReplayReqClean.addManual(binds, "j", at)
                changed = true
            }
        }
        return changed
    }

    private fun keysOf(node: Any?): List<String> = when (node) {
        is JSONObject -> node.keys().asSequence().toList()
        is JSONArray -> (0 until node.length()).map { it.toString() }
        else -> emptyList()
    }

    private fun child(node: Any?, key: String): Any? = when (node) {
        is JSONObject -> node.opt(key)
        is JSONArray -> node.opt(key.toInt())
        else -> null
    }

    private fun clear(node: Any?, key: String) {
        when (node) {
            is JSONObject -> node.put(key, JSONObject.NULL)
            is JSONArray -> node.put(key.toInt(), JSONObject.NULL)
        }
    }

    private fun form(body: String, binds: MutableList<JSONObject>): String {
        val parts = body.split('&').filter { it.isNotEmpty() }
        val keep = parts.filter { part ->
            val name = ReplayReqClean.decode(part.substringBefore('=').replace('+', ' '))
            val value = ReplayReqClean.decode(part.substringAfter('=', "").replace('+', ' '))
            val hidden = ReplayReqClean.risky(name, value)
            if (hidden) ReplayReqClean.addManual(binds, "f", name)
            !hidden
        }
        return if (keep.size == parts.size) body else keep.joinToString("&")
    }

    private fun multi(body: String, binds: MutableList<JSONObject>): String {
        val list = container(body) as? JSONArray ?: return body
        val keep = JSONArray()
        for (at in 0 until list.length()) {
            val pair = list.optJSONArray(at)
            val name = pair?.optString(0).orEmpty()
            if (pair != null && ReplayReqClean.risky(name, pair.opt(1))) {
                ReplayReqClean.addManual(binds, "m", name)
            } else {
                keep.put(list.opt(at))
            }
        }
        return if (keep.length() == list.length()) body else keep.toString()
    }
}
