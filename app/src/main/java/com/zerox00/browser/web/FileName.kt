package com.zerox00.browser.web

import java.net.URLDecoder

internal object FileName {
    private const val LIMIT = 120
    private const val EXTENSION_LIMIT = 12
    const val BINARY = "application/octet-stream"
    private val UNSAFE = Regex("""[\\/:*?"<>|\p{Cntrl}\u202A-\u202E\u2066-\u2069]""")
    private val WIDE = Regex("""filename\*\s*=\s*([\w-]+)'[^']*'([^;\s]+)""", RegexOption.IGNORE_CASE)
    private val QUOTED = Regex("""filename\s*=\s*"((?:\\.|[^"\\])*)"""", RegexOption.IGNORE_CASE)
    private val BARE = Regex("""filename\s*=\s*([^;"]+)""", RegexOption.IGNORE_CASE)
    private val ESCAPE = Regex("""\\(.)""")

    fun fromDisposition(header: String?): String? {
        if (header == null) return null
        WIDE.find(header)?.let { found -> decode(found.groupValues[2], found.groupValues[1])?.let { return it } }
        QUOTED.find(header)?.let { return it.groupValues[1].replace(ESCAPE, "$1") }
        return BARE.find(header)?.groupValues?.get(1)?.trim()
    }

    fun fromUrl(url: String): String? {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return null
        val path = url.substringBefore('#').substringBefore('?').substringAfter("://")
        val last = path.substringAfter('/', "").trimEnd('/').substringAfterLast('/')
        if (last.isEmpty()) return null
        return decode(last, "UTF-8") ?: last
    }

    fun clean(name: String): String {
        val safe = name.replace(UNSAFE, "_").trim().trim('.').trim()
        if (safe.isEmpty()) return "file"
        if (safe.length <= LIMIT) return safe
        val end = extension(safe)?.let { ".$it" }.orEmpty()
        return safe.take(LIMIT - end.length) + end
    }

    fun extension(name: String): String? = name.substringAfterLast('.', "")
        .takeIf { it.length in 1..EXTENSION_LIMIT && it.all(Char::isLetterOrDigit) }

    fun choose(
        disposition: String?,
        url: String,
        type: String?,
        extensionFor: (String) -> String?,
        typeFor: (String) -> String?,
    ): Pair<String, String> {
        val mime = type?.substringBefore(';')?.trim()?.lowercase().orEmpty().ifEmpty { BINARY }
        val base = clean(fromDisposition(disposition) ?: fromUrl(url) ?: "file")
        val known = if (mime == BINARY) null else extensionFor(mime)
        val ending = extension(base)
        if (ending == null) return (if (known == null) base else "$base.$known") to mime
        return base to (typeFor(ending.lowercase()) ?: BINARY)
    }

    private fun decode(value: String, charset: String): String? =
        runCatching { URLDecoder.decode(value.replace("+", "%2B"), charset) }.getOrNull()
}
