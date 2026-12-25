package com.zerox00.browser.web

import com.zerox00.browser.sites.SiteDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkRouteTest {
    private val sites = SiteDefaults.all()

    private fun keyOf(link: String) = LinkRoute.match(link, sites)?.site?.key

    @Test
    fun linksGoToTheSiteThatOwnsTheHost() {
        assertEquals("instagram", keyOf("https://www.instagram.com/p/abc/"))
        assertEquals("telegram", keyOf("https://t.me/someone"))
        assertEquals("whatsapp", keyOf("https://wa.me/123"))
        assertEquals("x", keyOf("https://twitter.com/user/status/1"))
        assertEquals("discord", keyOf("https://discord.gg/invite"))
        assertEquals("reddit", keyOf("https://old.reddit.com/r/x"))
    }

    @Test
    fun unsafeOrForeignLinksAreRefused() {
        assertNull(keyOf("http://instagram.com/"))
        assertNull(keyOf("https://evil.com/?u=instagram.com"))
        assertNull(keyOf("https://instagram.com.evil.com/"))
        assertNull(keyOf("https://user:pass@instagram.com/"))
        assertNull(keyOf("javascript:alert(1)"))
        assertNull(keyOf("https://appassets.androidplatform.net/assets/test/self.html"))
        assertNull(keyOf("not a link"))
    }

    @Test
    fun aSiteOnlyAcceptsItsOwnLinks() {
        val x = sites.first { it.key == "x" }
        assertTrue(LinkRoute.allowedFor(x, "https://x.com/home"))
        assertFalse(LinkRoute.allowedFor(x, "https://instagram.com/"))
    }
}
