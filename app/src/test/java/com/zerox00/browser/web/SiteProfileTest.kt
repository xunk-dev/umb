package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteProfileTest {
    @Test
    fun theNameIsStableAndFileSafe() {
        val name = SiteProfile.nameOf("chat.example.com")
        assertEquals(name, SiteProfile.nameOf("chat.example.com"))
        assertTrue(name.matches(Regex("mx[0-9a-f]{16}")))
    }

    @Test
    fun differentSitesGetDifferentProfiles() {
        assertNotEquals(SiteProfile.nameOf("a.example.com"), SiteProfile.nameOf("b.example.com"))
    }

    @Test
    fun aKeyNeverAppearsInTheName() {
        assertTrue(!SiteProfile.nameOf("secret-site-key").contains("secret"))
    }
}
