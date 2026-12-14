package com.umbra.browser.web

import com.umbra.browser.ghost.GhostProfile
import com.umbra.browser.sites.AgentKind
import com.umbra.browser.sites.Site
import org.junit.Assert.assertEquals
import org.junit.Test

class PageViewportTest {
    private val mobile = Site("id", "k", "n", "https://example.com", 0)
    private val desktop = mobile.copy(agent = AgentKind.DESKTOP)

    @Test
    fun widthFollowsTheSiteWhenGhostIsOff() {
        assertEquals(0, PageViewport.width(mobile, GhostProfile()))
        assertEquals(1024, PageViewport.width(desktop, GhostProfile(width = 412)))
    }

    @Test
    fun ghostPhoneLaysOutAtItsOwnScreenWidth() {
        val phone = GhostProfile(on = true, platform = "Linux armv81", width = 412, height = 915)
        assertEquals(412, PageViewport.width(desktop, phone))
    }

    @Test
    fun ghostDesktopNeverExceedsItsScreen() {
        val wide = GhostProfile(on = true, platform = "Win32", width = 1920, height = 1080)
        assertEquals(1024, PageViewport.width(mobile, wide))
    }
}
