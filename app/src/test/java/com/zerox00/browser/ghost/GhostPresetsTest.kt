package com.zerox00.browser.ghost

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GhostPresetsTest {
    private fun base(seed: Int) = GhostProfile(on = true, seed = seed)

    @Test
    fun everyPresetSurvivesCleaningAndHasNoConflicts() {
        for (preset in GhostPresets.all) {
            for (seed in listOf(1, 7, 42, -99, 123456)) {
                val applied = GhostPresets.apply(base(seed), preset.id)
                assertEquals(applied, applied.clean())
                assertTrue("${preset.id}/$seed: ${applied.conflicts()}", (applied.conflicts() - GhostConflict.UNFIXABLE).isEmpty())
            }
        }
    }

    @Test
    fun theChoiceIsSteadyForTheSameSeedAndSalt() {
        assertEquals(GhostPresets.apply(base(5), GhostPresets.RANDOM, 3), GhostPresets.apply(base(5), GhostPresets.RANDOM, 3))
    }

    @Test
    fun differentSitesCanGetDifferentComputers() {
        val shapes = (0 until 40).map { GhostPresets.apply(base(11), "win_laptop", "site$it".hashCode()).run { "$width$cores" } }
        assertTrue(shapes.toSet().size > 1)
    }

    @Test
    fun randomNeverPicksAComputer() {
        for (seed in 0 until 50) {
            val applied = GhostPresets.apply(base(seed), GhostPresets.RANDOM, seed * 7)
            assertTrue("$seed ${applied.platform}", !GhostPresets.isDesktop(applied.platform))
            assertTrue(applied.conflicts().isEmpty())
        }
    }

    @Test
    fun theAndroidPresetSpoofsOnlyTheScreen() {
        val after = GhostPresets.apply(GhostProfile(on = true, seed = 9, cores = 16, memory = 8.0, width = 1920, height = 1080, ratio = 1.0, depth = 24), "android")
        assertEquals(0, after.cores)
        assertEquals(0.0, after.memory, 0.0)
        assertTrue(after.width in listOf(360, 393, 412))
        assertTrue(after.height in listOf(800, 873, 915))
        assertTrue(after.ratio in listOf(3.0, 2.75, 2.625))
        assertEquals(0, after.depth)
        assertEquals("Linux armv81", after.platform)
        assertTrue(after.conflicts().isEmpty())
        val script = after.script()
        assertTrue(!script.contains("cores:") && script.contains("width:") && !script.contains("memory:"))
    }

    @Test
    fun unknownPresetChangesNothing() {
        assertEquals(base(1), GhostPresets.apply(base(1), "nope"))
    }

    @Test
    fun conflictsAreFound() {
        assertTrue(GhostConflict.CORES in GhostProfile(platform = "MacIntel", cores = 32).conflicts())
        assertTrue(GhostConflict.AGENT_SYSTEM in GhostProfile(platform = "Win32", agent = "Mozilla/5.0 (Linux; Android 10)").conflicts())
        assertTrue(GhostConflict.LANG_ZONE in GhostProfile(lang = "ar-PS", zone = "America/New_York").conflicts())
        assertTrue(GhostConflict.DESKTOP_SCREEN in GhostProfile(platform = "Win32", width = 412, height = 915).conflicts())
        assertTrue(GhostConflict.PHONE_SCREEN in GhostProfile(platform = "Linux armv81", width = 1920, height = 1080).conflicts())
        assertTrue(GhostConflict.FONTS in GhostProfile(platform = "Win32").conflicts())
        assertTrue(GhostConflict.FONTS !in GhostProfile(platform = "Linux armv81").conflicts())
        assertTrue(GhostConflict.GPU in GhostProfile(platform = "Win32").conflicts())
        assertTrue(GhostConflict.GPU !in GhostProfile(platform = "Linux armv81").conflicts())
        assertTrue(GhostConflict.MEMORY in GhostProfile(platform = "MacIntel", memory = 4.0).conflicts())
        assertTrue(GhostProfile().conflicts().isEmpty())
    }

    @Test
    fun zoneGeoTouchAndScreenDetailsAreSent() {
        val script = GhostProfile(on = true, zone = "Asia/Gaza", geo = true, ratio = 2.0, depth = 24, hideTouch = true).script()
        assertTrue(script.contains("zone:\"Asia/Gaza\""))
        assertTrue(script.contains("geo:true"))
        assertTrue(script.contains("ratio:2.0"))
        assertTrue(script.contains("depth:24"))
        assertTrue(script.contains("hideTouch:true"))
    }

    @Test
    fun unknownZonesAreDropped() {
        assertEquals("", GhostProfile(zone = "Mars/Base").clean().zone)
        assertNotEquals("", GhostProfile(zone = "Asia/Gaza").clean().zone)
    }
}
