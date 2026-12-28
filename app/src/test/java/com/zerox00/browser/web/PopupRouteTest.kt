package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PopupRouteTest {
    @Test
    fun plainLinksStayInTheSameTab() {
        assertEquals("https://a.com/x", PopupRoute.sameTab(true, "https://a.com/x", "https://a.com/"))
    }

    @Test
    fun scriptWindowsBecomePopups() {
        assertNull(PopupRoute.sameTab(false, "https://a.com/x", "https://a.com/"))
        assertNull(PopupRoute.sameTab(true, "javascript:void(0)", "https://a.com/"))
        assertNull(PopupRoute.sameTab(true, "https://a.com/#", "https://a.com/"))
    }

    @Test
    fun onlyPhoneAndMailLinksLeaveTheApp() {
        assertEquals("mailto:a@b.com", PopupRoute.sameTab(true, "mailto:a@b.com", "https://a.com/"))
        assertEquals(false, AppLinks.isHandoff("intent://x"))
        assertEquals(false, AppLinks.isHandoff("file:///sdcard/x"))
    }

    @Test
    fun labelShowsTheRealHost() {
        assertEquals("evil.com", PopupRoute.label("https://google.com@evil.com/login"))
        assertEquals("http://a.com/p", PopupRoute.label("http://a.com/p?q=1"))
    }
}
