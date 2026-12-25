package com.zerox00.browser.ghost

import org.junit.Assert.assertEquals
import org.junit.Test

class GhostFixTest {
    @Test
    fun fixingClearsEveryFixableConflict() {
        val broken = GhostProfile(
            on = true, platform = "MacIntel", agent = GhostHints.PHONE_AGENT,
            cores = 32, memory = 2.0, width = 400, height = 800,
        )
        val fixed = GhostFix.fix(broken)
        assertEquals(emptyList<GhostConflict>(), GhostFix.open(fixed))
        assertEquals(GhostFix.CHECKS, GhostFix.score(fixed))
    }

    @Test
    fun restoringKeepsTheSwitchAndTheLanguage() {
        val worn = GhostProfile(on = true, lang = "ar", platform = "Win32", cores = 8)
        assertEquals(GhostProfile(on = true, lang = "ar"), GhostFix.restored(worn))
    }
}
