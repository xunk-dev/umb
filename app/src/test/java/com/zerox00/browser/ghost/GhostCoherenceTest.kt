package com.zerox00.browser.ghost

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GhostCoherenceTest {
    private val iphone = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 Mobile/15E148"

    @Test
    fun aSystemAlwaysComesWithItsOwnAgent() {
        val windows = GhostProfile(on = true, platform = "Win32")
        assertTrue(windows.agentOverride(141)!!.contains("Windows NT"))
        val mismatch = windows.copy(agent = GhostHints.PHONE_AGENT)
        assertTrue(mismatch.agentOverride(141)!!.contains("Windows NT"))
        assertEquals("Windows", mismatch.hints()!!.platform)
    }

    @Test
    fun anAgentAloneBringsItsSystem() {
        val mac = GhostProfile(on = true, agent = GhostPresets.agentFor("MacIntel")!!)
        assertEquals("MacIntel", mac.effective().platform)
        assertTrue(mac.script().contains("platform:\"MacIntel\""))
    }

    @Test
    fun aForeignAgentIsLeftAsWritten() {
        val profile = GhostProfile(on = true, agent = iphone)
        assertEquals("", profile.effective().platform)
        assertEquals(iphone, profile.agentOverride())
        assertTrue(GhostHints.forAgent(iphone).mobile)
    }

    @Test
    fun theChromeVersionFollowsTheAgent() {
        assertEquals(120, GhostHints.majorOf("x Chrome/120.0.0.0 y"))
        assertEquals(null, GhostHints.majorOf(iphone))
    }
}
