package com.zerox00.browser.sites

import java.net.URI

internal object IconSources {
    private val META = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val BASE = Regex("""<base\b[^>]*\bhref\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val CONTENT = Regex("""\bcontent\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
    private val LD_LOGO = Regex(""""logo"\s*:\s*(?:\{[^\{\}]*?"url"\s*:\s*)?"([^"]+)"""")
    private val PACKAGE = Regex("""[A-Za-z]\w*(\.[A-Za-z]\w*)+""")

    fun base(html: String, page: URI): URI =
        BASE.find(html)?.let { runCatching { page.resolve(it.groupValues[1]) }.getOrNull() } ?: page

    private fun meta(html: String, key: String): String? = META.findAll(html)
        .map { it.value }
        .firstOrNull { it.contains("\"$key\"", true) || it.contains("'$key'", true) }
        ?.let { CONTENT.find(it)?.groupValues?.get(1) }
        ?.replace("&amp;", "&")

    fun logos(html: String, page: String): List<String> {
        val ld = LD_LOGO.find(html)?.groupValues?.get(1)?.replace("\\/", "/")
        return listOfNotNull(meta(html, "og:logo"), ld, meta(html, "msapplication-TileImage"))
            .mapNotNull { runCatching { URI(page).resolve(it).toString() }.getOrNull() }
            .filter { it.startsWith("https://") }
    }

    fun storePage(html: String): String? {
        val id = meta(html, "al:android:package")
            ?: meta(html, "google-play-app")?.substringAfter("app-id=", "")?.substringBefore(',')
            ?: meta(html, "twitter:app:id:googleplay")
        val clean = id?.trim()?.takeIf { PACKAGE.matches(it) } ?: return null
        return "https://play.google.com/store/apps/details?id=$clean"
    }

    fun storeIcon(html: String): String? =
        meta(html, "og:image")?.takeIf { it.startsWith("https://play-lh.googleusercontent.com/") }
            ?.substringBefore('=')?.plus("=s512")
}
