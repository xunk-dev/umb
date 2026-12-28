package com.zerox00.browser.sites

import org.junit.Assert.assertEquals
import org.junit.Test

class PageNameTest {
    private val url = "https://www.majlis.chat/inbox"

    @Test
    fun prefersTheDeclaredSiteName() {
        val html = "<meta property=\"og:site_name\" content=\"Majlis &amp; Co\"><title>Inbox</title>"
        assertEquals("Majlis & Co", PageName.parse(html, url))
    }

    @Test
    fun skipsLoginTitles() {
        assertEquals("Majlis", PageName.parse("<title>Log in</title>", url))
    }

    @Test
    fun readsTheDeclaredCharset() {
        val bytes = "<meta charset=\"windows-1256\"><title>مجلس</title>".toByteArray(charset("windows-1256"))
        assertEquals("مجلس", PageName.parse(PageText.decode(bytes, null), url))
    }
}
