package com.zerox00.browser.ghost

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GhostSiteProfileTest {
    private val saved = GhostDevices.all
    private val global = GhostPresets.apply(GhostProfile(on = true, seed = 77, noise = true), "win_desktop")

    @Before
    fun addCatalogDevice() {
        val preset = GhostPreset("test_mac", "MacIntel", "agent", listOf(10), listOf(8.0), listOf(GhostScreen(1512, 982, 2.0)))
        GhostDevices.install(listOf(GhostDevice("Test", "Model", GhostDevices.PRO, "laptop", "Chip", preset)))
    }

    @After
    fun restoreCatalog() {
        GhostDevices.install(saved)
    }

    @Test
    fun choosingAPhoneShowsTouchAgain() {
        val hidden = global.copy(hideTouch = true)
        for (id in listOf("android", GhostPresets.RANDOM)) {
            val phone = GhostPresets.apply(hidden, id)
            assertFalse(id, phone.hideTouch)
            assertFalse(id, phone.script().contains("hideTouch"))
        }
    }

    @Test
    fun choosingAComputerKeepsTouchHidden() {
        assertTrue(GhostPresets.apply(global.copy(hideTouch = true), "mac").hideTouch)
    }

    @Test
    fun aStoredPhoneWithHiddenTouchIsRepaired() {
        val stored = GhostProfile(on = true, platform = "Linux armv81", hideTouch = true)
        assertFalse(stored.clean().hideTouch)
        assertFalse(stored.script().contains("hideTouch"))
    }

    @Test
    fun theSiteDeviceWinsOverTheGlobalOne() {
        assertEquals("MacIntel", GhostSiteProfile.load(global, "mac", "x").platform)
        assertEquals("Linux armv81", GhostSiteProfile.load(global, "android", "x").platform)
        assertEquals("test_mac", GhostSiteProfile.load(global, "test_mac", "x").preset)
        assertEquals(1512, GhostSiteProfile.load(global, "test_mac", "x").width)
    }

    @Test
    fun withoutAKnownSiteDeviceTheGlobalOneIsUsed() {
        for (choice in listOf("", "gone_device")) {
            val seen = GhostSiteProfile.load(global, choice, "x")
            assertEquals(global, seen.copy(seed = global.seed))
        }
        assertEquals("", GhostSiteProfile.known("gone_device"))
        assertEquals("test_mac", GhostSiteProfile.known("test_mac"))
    }

    @Test
    fun aStoppedGhostIgnoresTheSiteDevice() {
        val off = global.copy(on = false)
        assertEquals(off, GhostSiteProfile.load(off, "mac", "x"))
    }

    @Test
    fun everySiteGetsItsOwnSteadySeed() {
        val seeds = listOf("instagram", "messenger", "telegram", "whatsapp").map { GhostSiteProfile.load(global, "", it).seed }
        assertEquals(seeds.size, seeds.toSet().size)
        assertFalse(global.seed in seeds)
        assertEquals(seeds.first(), GhostSiteProfile.load(global, "", "instagram").seed)
        assertNotEquals(seeds.first(), GhostSiteProfile.load(global.copy(seed = 78), "", "instagram").seed)
    }

    @Test
    fun theSiteSeedDoesNotChangeTheRandomPick() {
        for (key in listOf("a", "b", "c", "d", "e")) {
            val picked = GhostPresets.apply(global, GhostPresets.RANDOM, key.hashCode())
            assertEquals(picked, GhostSiteProfile.load(global, GhostPresets.RANDOM, key).copy(seed = global.seed))
        }
    }

    @Test
    fun aSiteWearsItsTemplateAndFallsBackWithoutIt() {
        val base = GhostProfile(on = true, lang = "ar")
        val work = mapOf("work" to GhostProfile(platform = "Win32", cores = 8))
        val worn = GhostSiteProfile.wear(base, "tpl:work", "site", work)
        assertEquals(GhostProfile(on = true, lang = "ar", platform = "Win32", cores = 8), worn)
        assertEquals(base, GhostSiteProfile.wear(base, "tpl:gone", "site", work))
        assertEquals("", GhostSiteProfile.known("tpl:gone", work))
    }
}
