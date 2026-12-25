package com.zerox00.browser.sites

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IconLinksTest {
    private val page = "https://www.example.com/app/inbox"

    @Test
    fun svgComesFirstThenTheLargestSize() {
        val html = """
            <link rel="icon" href="/small.png" sizes="32x32">
            <link rel="apple-touch-icon" href="/touch.png">
            <link rel="icon" type="image/svg+xml" href="/logo.svg">
            <link rel="icon" href="/big.png" sizes="192x192">
        """
        val list = IconLinks.parse(html, page)
        assertEquals(
            listOf(
                "https://www.example.com/logo.svg",
                "https://www.example.com/big.png",
                "https://www.example.com/touch.png",
                "https://www.example.com/small.png",
            ),
            list.take(4),
        )
    }

    @Test
    fun relativeLinksResolveAgainstThePage() {
        val list = IconLinks.parse("<link rel='shortcut icon' href='fav.ico'>", page)
        assertEquals("https://www.example.com/app/fav.ico", list.first())
    }

    @Test
    fun theSitesOwnPathsAreTheFallback() {
        val list = IconLinks.parse("", page)
        assertEquals(
            listOf(
                "https://www.example.com/favicon.svg",
                "https://www.example.com/apple-touch-icon.png",
                "https://www.example.com/favicon.ico",
            ),
            list,
        )
    }

    @Test
    fun onlyHttpsIconsAreKeptAndMaskIconsAreSkipped() {
        val html = """
            <link rel="icon" href="http://plain.test/a.png">
            <link rel="mask-icon" href="/mask.svg">
            <link rel="stylesheet" href="/x.css">
        """
        val list = IconLinks.parse(html, page)
        assertTrue(list.none { it.startsWith("http://") || it.endsWith("mask.svg") || it.endsWith("x.css") })
    }

    @Test
    fun duplicatesCollapse() {
        val list = IconLinks.parse("<link rel='icon' href='/favicon.ico'>", page)
        assertEquals(1, list.count { it.endsWith("/favicon.ico") })
    }
}
