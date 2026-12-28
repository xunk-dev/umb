package com.zerox00.browser.ghost

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GhostHintsTest {
    @Test
    fun everyPlatformHasMatchingHints() {
        assertEquals("Windows", GhostHints.of("Win32")!!.platform)
        assertEquals("macOS", GhostHints.of("MacIntel")!!.platform)
        assertEquals("Linux", GhostHints.of("Linux x86_64")!!.platform)
        val phone = GhostHints.of("Linux armv81")!!
        assertEquals("Android", phone.platform)
        assertTrue(phone.mobile)
        assertFalse(GhostHints.of("Win32")!!.mobile)
        assertNull(GhostHints.of(""))
    }

    @Test
    fun presetsFollowTheRealBrowserVersion() {
        val applied = GhostPresets.apply(GhostProfile(on = true, seed = 3), "win_laptop")
        assertTrue(applied.agent.contains(GhostHints.PLACEHOLDER))
        val agent = applied.agentOverride(141)!!
        assertTrue(agent.contains("Chrome/141.0.0.0"))
        assertFalse(agent.contains(GhostHints.PLACEHOLDER))
    }

    @Test
    fun hintsNeedTheGhostOnAndASystem() {
        assertNull(GhostProfile(on = false, platform = "Win32").hints())
        assertNull(GhostProfile(on = true).hints())
        assertEquals("Windows", GhostProfile(on = true, platform = "Win32").hints()!!.platform)
    }

    @Test
    fun phoneAgentHidesTheModel() {
        val agent = GhostHints.phoneAgent(141)
        assertTrue(agent.contains("(Linux; Android 10; K)"))
        assertTrue(agent.contains("Chrome/141.0.0.0 Mobile"))
        assertFalse(agent.contains("wv") || agent.contains("Build/") || agent.contains("Version/"))
    }

    @Test
    fun everyAgentGetsPinnedHints() {
        val phone = GhostHints.forAgent(GhostHints.phoneAgent(141))
        assertEquals("Android", phone.platform)
        assertEquals("K", phone.model)
        assertEquals("10.0.0", phone.platformVersion)
        assertEquals("Windows", GhostHints.forAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64)").platform)
        assertEquals("macOS", GhostHints.forAgent("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7)").platform)
        assertEquals("Linux", GhostHints.forAgent("Mozilla/5.0 (X11; Linux x86_64)").platform)
        assertEquals("K", GhostHints.forAgent("Something odd").model)
    }
}
