package com.zerox00.browser.web

import android.content.Context

data class ProxyParts(val scheme: String, val host: String, val port: Int) {
    val socks: Boolean get() = scheme.startsWith("socks")
}

object ProxyUrl {
    private val PATTERN = Regex("^(https?|socks5?)://([A-Za-z0-9.-]+|\\[[0-9A-Fa-f:]+\\]):(\\d{1,5})$", RegexOption.IGNORE_CASE)

    fun parse(text: String): String? {
        val clean = text.trim()
        val match = PATTERN.matchEntire(clean) ?: return null
        val port = match.groupValues[3].toInt()
        if (port !in 1..65535) return null
        return match.groupValues[1].lowercase() + clean.substring(match.groupValues[1].length)
    }

    fun split(text: String): ProxyParts? {
        val match = PATTERN.matchEntire(text.trim()) ?: return null
        val port = match.groupValues[3].toInt()
        if (port !in 1..65535) return null
        return ProxyParts(match.groupValues[1].lowercase(), match.groupValues[2].trim('[', ']').lowercase(), port)
    }
}

class ProxyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("zerox_proxy", Context.MODE_PRIVATE)

    val on: Boolean get() = prefs.getBoolean("on", false)
    val url: String get() = prefs.getString("url", "").orEmpty()
    val user: String get() = prefs.getString("user", "").orEmpty()
    val hasPassword: Boolean get() = prefs.getString("pass", "").orEmpty().isNotEmpty()

    fun save(on: Boolean, url: String, user: String = this.user, password: String? = null): Boolean {
        val name = user.trim().take(MAX_USER)
        val sealed = when {
            name.isEmpty() -> ""
            password == null -> prefs.getString("pass", "").orEmpty()
            password.isEmpty() -> ""
            else -> ProxySecret.seal(password.take(MAX_PASSWORD)) ?: return false
        }
        prefs.edit().putBoolean("on", on).putString("url", url.trim().take(MAX_URL))
            .putString("user", name).putString("pass", sealed).apply()
        return true
    }

    fun credentials(): Pair<String, String>? {
        val name = user.ifEmpty { return null }
        val secret = ProxySecret.open(prefs.getString("pass", "").orEmpty()) ?: return null
        return name to secret
    }

    private companion object {
        const val MAX_URL = 200
        const val MAX_USER = 100
        const val MAX_PASSWORD = 200
    }
}
