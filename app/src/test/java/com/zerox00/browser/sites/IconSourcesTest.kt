package com.zerox00.browser.sites

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconSourcesTest {
    @Test
    fun theNamedAppLeadsToItsStorePage() = assertEquals(
        "https://play.google.com/store/apps/details?id=com.example.app",
        IconSources.storePage("""<meta property="al:android:package" content="com.example.app">"""),
    )

    @Test
    fun aStrangePackageNameIsRefused() =
        assertNull(IconSources.storePage("""<meta property="al:android:package" content="x&evil=1">"""))

    @Test
    fun structuredDataLogoIsFound() = assertEquals(
        listOf("https://a.test/logo.png"),
        IconSources.logos("""{"logo":{"@type":"ImageObject","url":"\/logo.png"}}""", "https://a.test/x"),
    )
}
