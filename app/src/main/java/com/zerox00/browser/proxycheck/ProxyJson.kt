package com.zerox00.browser.proxycheck

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

internal object ProxyJson {
    private val HOSTS = listOf("ip", "host", "address", "ip_address", "ipAddress", "server", "hostname")
    private val PORTS = listOf("port", "proxy_port", "proxyPort")
    private val KINDS = listOf("protocols", "protocol", "type", "scheme", "proxy_type", "types")
    private val USERS = listOf("username", "user", "login")
    private val PASSES = listOf("password", "pass")

    fun extract(text: String): List<ProxyEntry>? {
        val root: Any? = try {
            JSONTokener(text).nextValue()
        } catch (e: JSONException) {
            return null
        }
        val out = ArrayList<ProxyEntry>()
        walk(root, out)
        return out
    }

    private fun walk(node: Any?, out: MutableList<ProxyEntry>) {
        when (node) {
            is JSONArray -> for (i in 0 until node.length()) walk(node.opt(i), out)
            is JSONObject -> {
                val entry = fromObject(node)
                if (entry != null) out.add(entry) else node.keys().forEach { walk(node.opt(it), out) }
            }
            is String -> out.addAll(ProxyListParser.lineEntries(node.trim()))
        }
    }

    private fun fromObject(obj: JSONObject): ProxyEntry? {
        val host = firstText(obj, HOSTS) ?: return null
        val port = firstText(obj, PORTS)
        val text = if (port == null) host else "$host:$port"
        val base = ProxyListParser.lineEntries(text).firstOrNull() ?: return null
        val user = if (base.user.isEmpty()) firstText(obj, USERS).orEmpty() else base.user
        val pass = if (base.pass.isEmpty()) firstText(obj, PASSES).orEmpty() else base.pass
        return base.copy(kind = base.kind ?: kindOf(obj), user = user, pass = pass)
    }

    private fun firstText(obj: JSONObject, keys: List<String>): String? {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val value = obj.opt(key)
            if (value is String || value is Number) return value.toString()
        }
        return null
    }

    private fun kindOf(obj: JSONObject): ProxyKind? {
        for (key in KINDS) {
            val value = obj.opt(key)
            if (value is String) ProxyKind.fromWord(value.trim())?.let { return it }
            if (value is JSONArray) {
                for (i in 0 until value.length()) ProxyKind.fromWord(value.optString(i).trim())?.let { return it }
            }
        }
        return null
    }
}
