package com.zerox00.browser.proxycheck

import java.io.ByteArrayOutputStream

internal object ProxyTokens {
    private val IPV4 = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")
    private val NAME = Regex("^(?=.{1,253}$)([A-Za-z0-9_]([A-Za-z0-9_-]{0,61}[A-Za-z0-9_])?\\.)+[A-Za-z]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?$")
    private val BRACKET = Regex("^\\[([0-9A-Fa-f:.]+)\\]:(\\d{1,5})$")

    fun ipv4(text: String): Boolean {
        val match = IPV4.matchEntire(text) ?: return false
        return match.groupValues.drop(1).all { it.toInt() <= 255 }
    }

    fun isHost(text: String): Boolean = ipv4(text) || NAME.matches(text) || text.equals("localhost", ignoreCase = true)

    fun isPort(text: String): Boolean = text.length in 1..5 && text.all { it in '0'..'9' } && text.toInt() in 1..65535

    fun canon(host: String): String {
        val match = IPV4.matchEntire(host) ?: return host.lowercase()
        return match.groupValues.drop(1).joinToString(".") { it.toInt().toString() }
    }

    fun pair(host: String, port: String): Pair<String, Int>? =
        if (isHost(host) && isPort(port)) canon(host) to port.toInt() else null

    fun endpoint(text: String): Pair<String, Int>? {
        val bracket = BRACKET.matchEntire(text)
        if (bracket != null) {
            val port = bracket.groupValues[2]
            val host = bracket.groupValues[1]
            return if (host.contains(':') && isPort(port)) host.lowercase() to port.toInt() else null
        }
        val cut = text.lastIndexOf(':')
        if (cut <= 0) return null
        val host = text.substring(0, cut)
        return if (host.contains(':')) null else pair(host, text.substring(cut + 1))
    }
}

internal object Percent {
    private const val HEX = "0123456789ABCDEF"

    fun encode(text: String): String {
        val out = StringBuilder()
        for (byte in text.toByteArray(Charsets.UTF_8)) {
            val value = byte.toInt() and 0xFF
            val char = value.toChar()
            if (value < 128 && (char.isLetterOrDigit() || char == '-' || char == '.' || char == '_' || char == '~')) {
                out.append(char)
            } else {
                out.append('%').append(HEX[value shr 4]).append(HEX[value and 15])
            }
        }
        return out.toString()
    }

    fun decode(text: String): String {
        if (!text.contains('%')) return text
        val bytes = text.toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        var i = 0
        while (i < bytes.size) {
            val high = if (bytes[i] == '%'.code.toByte() && i + 2 < bytes.size) Character.digit(bytes[i + 1].toInt().toChar(), 16) else -1
            val low = if (high >= 0) Character.digit(bytes[i + 2].toInt().toChar(), 16) else -1
            if (high >= 0 && low >= 0) {
                out.write(high * 16 + low)
                i += 3
            } else {
                out.write(bytes[i].toInt())
                i++
            }
        }
        return String(out.toByteArray(), Charsets.UTF_8)
    }
}
