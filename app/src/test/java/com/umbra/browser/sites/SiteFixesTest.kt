package com.umbra.browser.sites

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteFixesTest {
    private val old = BlockRules(video = true, feed = true, ads = true)

    private fun stored(key: String): Site =
        SiteDefaults.all().first { it.key == key }.copy(agent = AgentKind.MOBILE, block = old)

    @Test
    fun oldVideoBlockIsLiftedOnBuiltInSites() {
        val fixed = SiteFixes.apply(listOf(stored("telegram"))).first()
        assertFalse(fixed.block.video)
        assertFalse(fixed.block.feed)
        assertTrue(fixed.block.ads)
    }

    @Test
    fun sitesThatPushTheAppMoveToDesktop() {
        val fixed = SiteFixes.apply(listOf(stored("tiktok"), stored("telegram"))).associateBy { it.key }
        assertEquals(AgentKind.DESKTOP, fixed.getValue("tiktok").agent)
        assertEquals(AgentKind.MOBILE, fixed.getValue("telegram").agent)
    }

    @Test
    fun customSitesAndOwnChoicesAreKept() {
        val custom = Site("u1", "", "mine", "https://example.com", SiteColors.Ash, block = old)
        val own = stored("reddit").copy(agent = AgentKind.CUSTOM, customAgent = "Mozilla/5.0 mine")
        val fixed = SiteFixes.apply(listOf(custom, own))
        assertEquals(custom, fixed[0])
        assertEquals(AgentKind.CUSTOM, fixed[1].agent)
        assertEquals("Mozilla/5.0 mine", fixed[1].customAgent)
    }

    @Test
    fun laterFixOnlyShowsTheFeed() {
        val fixed = SiteFixes.apply(listOf(stored("tiktok")), 1).first()
        assertEquals(AgentKind.MOBILE, fixed.agent)
        assertTrue(fixed.block.video)
        assertFalse(fixed.block.feed)
    }

    @Test
    fun defaultsNoLongerBlockVideo() {
        assertTrue(SiteDefaults.all().none { it.block.video })
    }
}
