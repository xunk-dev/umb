package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLinksTest {
    @Test
    fun fallbackAddressIsTakenFromTheIntent() {
        val link = "intent://www.instagram.com/direct/inbox/#Intent;scheme=https;package=com.instagram.android;" +
            "S.browser_fallback_url=https%3A%2F%2Fwww.instagram.com%2Fdirect%2Finbox%2F;end"
        assertEquals("https://www.instagram.com/direct/inbox/", AppLinks.fallback(link))
    }

    @Test
    fun webIntentWithoutFallbackIsRebuilt() {
        val link = "intent://www.reddit.com/chat#Intent;scheme=https;package=com.reddit.frontpage;end"
        assertEquals("https://www.reddit.com/chat", AppLinks.fallback(link))
    }

    @Test
    fun appOnlyIntentsGiveNothing() {
        assertNull(AppLinks.fallback("intent://scan/#Intent;scheme=zxing;end"))
        assertNull(AppLinks.fallback("tg://resolve?domain=durov"))
        assertNull(AppLinks.fallback("intent://x/#Intent;scheme=app;S.browser_fallback_url=market%3A%2F%2Fdetails%3Fid%3Dx;end"))
    }

    @Test
    fun storePagesAreRecognisedButOtherGooglePagesAreNot() {
        assertTrue(AppLinks.isStore("play.google.com", "/store/apps/details"))
        assertTrue(AppLinks.isStore("apps.apple.com", "/app/id1"))
        assertTrue(AppLinks.isStore("abc.onelink.me", "/x"))
        assertTrue(AppLinks.isStore("reddit.app.link", "/x"))
        assertFalse(AppLinks.isStore("play.google.com", "/log"))
        assertFalse(AppLinks.isStore("www.instagram.com", "/direct/inbox/"))
        assertFalse(AppLinks.isStore("notapp.link", "/"))
    }
}
