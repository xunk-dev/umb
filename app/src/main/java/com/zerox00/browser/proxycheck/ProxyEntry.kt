package com.zerox00.browser.proxycheck

internal enum class ProxyKind(val scheme: String) {
    HTTP("http"),
    HTTPS("https"),
    SOCKS4("socks4"),
    SOCKS5("socks5"),
    SOCKS("socks");

    fun candidates(): List<ProxyKind> = if (this == SOCKS) listOf(SOCKS5, SOCKS4) else listOf(this)

    companion object {
        fun fromWord(word: String): ProxyKind? = when (word.lowercase()) {
            "http" -> HTTP
            "https" -> HTTPS
            "socks4", "socks4a" -> SOCKS4
            "socks5", "socks5h" -> SOCKS5
            "socks" -> SOCKS
            else -> null
        }
    }
}

internal data class ProxyEntry(
    val kind: ProxyKind?,
    val host: String,
    val port: Int,
    val user: String = "",
    val pass: String = "",
) {
    val key: String get() = "${kind?.scheme.orEmpty()}|$host|$port|$user|$pass"

    fun withKind(found: ProxyKind): ProxyEntry = copy(kind = found)

    fun label(): String = "${(kind ?: ProxyKind.HTTP).scheme}://${shownHost()}:$port"

    fun url(): String {
        val login = when {
            user.isEmpty() -> ""
            pass.isEmpty() -> Percent.encode(user) + "@"
            else -> Percent.encode(user) + ":" + Percent.encode(pass) + "@"
        }
        return "${(kind ?: ProxyKind.HTTP).scheme}://$login${shownHost()}:$port"
    }

    private fun shownHost(): String = if (host.contains(':')) "[$host]" else host
}
