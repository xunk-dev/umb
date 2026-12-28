package com.zerox00.browser.web

import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.sites.AgentKind
import com.zerox00.browser.sites.Site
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

    @Test
    fun desktopWithoutGhostAlsoDescribesADesktopScreen() {
        assertEquals("{base:1024,fit:true,screen:true,cap:0}", PageViewport.config(desktop, GhostProfile()))
        assertEquals("{base:0,fit:true,screen:false,cap:0}", PageViewport.config(mobile, GhostProfile()))
    }

    @Test
    fun ghostScreenIsNeverContradictedByFitting() {
        val phone = GhostProfile(on = true, platform = "Linux armv81", width = 412, height = 915)
        assertEquals("{base:412,fit:false,screen:false,cap:412}", PageViewport.config(mobile, phone))
    }
}
