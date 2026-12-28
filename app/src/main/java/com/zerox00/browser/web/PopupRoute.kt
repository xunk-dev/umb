package com.zerox00.browser.web

internal object PopupRoute {
    fun sameTab(plainLink: Boolean, href: String?, current: String?): String? {
        if (!plainLink || href == null) return null
        if (AppLinks.isHandoff(href)) return href
        if (!href.startsWith("https://") && !href.startsWith("http://")) return null
        if (href.substringBefore('#') == current?.substringBefore('#')) return null
        return href
    }

    fun label(url: String?): String {
        val text = url.orEmpty()
        val host = text.substringAfter("://", "").takeWhile { it != '/' && it != '?' && it != '#' }.substringAfter('@')
        return if (text.startsWith("https://")) host else text.substringBefore('?').take(MAX_LABEL)
    }

    private const val MAX_LABEL = 80
}
