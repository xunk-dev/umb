package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountSlotsTest {
    @Test
    fun theFirstSlotKeepsTheExistingProfile() {
        assertEquals("instagram", AccountSlots.profileKey("instagram", 0))
        assertEquals(SiteProfile.nameOf("instagram"), SiteProfile.nameOf(AccountSlots.profileKey("instagram", 0)))
    }

    @Test
    fun everySlotHasItsOwnFileSafeProfile() {
        val names = (0 until AccountSlots.COUNT).map { SiteProfile.nameOf(AccountSlots.profileKey("instagram", it)) }
        assertEquals(AccountSlots.COUNT, names.toSet().size)
        assertTrue(names.all { it.matches(Regex("mx[0-9a-f]{16}")) })
    }

    @Test
    fun slotsOfDifferentSitesNeverCollide() {
        assertNotEquals(
            SiteProfile.nameOf(AccountSlots.profileKey("a", 1)),
            SiteProfile.nameOf(AccountSlots.profileKey("b", 1)),
        )
    }
}
