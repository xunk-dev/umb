package com.umbra.browser.ghost

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GhostDevicesTest {
    private val dir = File("src/main/assets/umbra/devices")
    private val texts: List<String> get() = dir.listFiles { f -> f.name.endsWith(".json") }!!.sortedBy { it.name }.map { it.readText() }

    @Before
    fun install() {
        GhostDevices.install(GhostDevices.merge(texts))
    }

    private fun base(seed: Int) = GhostProfile(on = true, seed = seed)

    @Test
    fun noEntryInTheShippedFilesIsSkipped() {
        val written = texts.sumOf { JSONObject(it).getJSONArray("devices").length() }
        assertTrue(written > 40)
        assertEquals(written, GhostDevices.all.size)
    }

    @Test
    fun idsAreUniqueAndNeverClashWithBuiltInPresets() {
        val ids = GhostDevices.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.none { id -> GhostPresets.all.any { it.id == id } || id == GhostPresets.RANDOM })
    }

    @Test
    fun everyDeviceYieldsACleanProfileWithoutFixableConflicts() {
        for (device in GhostDevices.all) {
            for (seed in listOf(1, 7, 42, -99, 123456)) {
                val applied = GhostPresets.apply(base(seed), device.id)
                assertEquals(device.id, applied.preset)
                assertEquals("${device.id}/$seed", applied, applied.clean())
                assertTrue("${device.id}/$seed: ${applied.conflicts()}", (applied.conflicts() - GhostConflict.UNFIXABLE).isEmpty())
                assertEquals(device.preset.gpu, applied.gpu)
                assertTrue(applied.cores in device.preset.cores)
                assertTrue(applied.memory in device.preset.memory)
                assertTrue(applied.width >= 800 && applied.height > 0 && applied.ratio >= 1.0)
            }
        }
    }

    @Test
    fun theScriptCarriesTheGraphicsCardOfTheDevice() {
        for (device in GhostDevices.all) {
            val script = GhostPresets.apply(base(3), device.id).script()
            assertTrue(device.id, script.contains("gpu:\"${device.preset.gpu}\""))
            assertTrue(device.id, script.contains("platform:\"${device.preset.platform}\""))
            assertTrue(device.id, script.contains("cores:"))
        }
    }

    @Test
    fun theBrowserIdentityMatchesTheSystemOfTheDevice() {
        for (device in GhostDevices.all) {
            val agent = GhostPresets.apply(base(2), device.id).agent
            val expected = when (device.preset.platform) {
                "Win32" -> "Windows NT"
                "MacIntel" -> "Macintosh"
                else -> "X11; Linux"
            }
            assertTrue("${device.id}: $agent", agent.contains(expected))
            assertTrue(agent.contains(GhostHints.PLACEHOLDER))
        }
    }

    @Test
    fun theCatalogCoversSeveralMakersInBothTiers() {
        val brands = GhostDevices.brands()
        assertTrue(brands.size >= 6)
        assertEquals(GhostDevices.GENERIC, brands.last())
        assertTrue(GhostDevices.all.any { it.tier == GhostDevices.PRO })
        assertTrue(GhostDevices.all.any { it.tier == GhostDevices.MID })
        for (brand in brands.filter { it != "Microsoft" }) {
            val tiers = GhostDevices.all.filter { it.brand == brand }.map { it.tier }.toSet()
            assertTrue("$brand has $tiers", GhostDevices.MID in tiers)
        }
    }

    @Test
    fun theGraphicsCardFitsTheSystemOfEveryDevice() {
        for (device in GhostDevices.all) {
            val gpu = device.preset.gpu
            when (device.preset.platform) {
                "MacIntel" -> assertTrue(device.id, gpu.contains("Metal Renderer: Apple"))
                "Win32" -> assertTrue(device.id, gpu.contains("Direct3D11"))
                else -> assertTrue(device.id, gpu.contains("Mesa") || gpu.contains("OpenGL"))
            }
        }
    }

    @Test
    fun aDevicePickedForOneSiteSurvivesRotationAndBackup() {
        val id = GhostDevices.all.first { it.preset.cores.size > 1 }.id
        val chosen = GhostPresets.apply(base(11), id)
        val rotated = GhostPresets.apply(chosen.copy(seed = 99), id)
        assertEquals(chosen.gpu, rotated.gpu)
        val backup = GhostJson.decode(GhostJson.encode(GhostBackup(chosen, mapOf("site" to id))))!!
        assertEquals(chosen, backup.profile)
        assertEquals(mapOf("site" to id), backup.sites)
    }

    @Test
    fun anUnknownDeviceInABackupIsDropped() {
        GhostDevices.install(emptyList())
        val chosen = GhostProfile(on = true, preset = "dell_xps_15_9530")
        val backup = GhostJson.decode(GhostJson.encode(GhostBackup(chosen, mapOf("site" to "dell_xps_15_9530"))))!!
        assertEquals("", backup.profile.preset)
        assertTrue(backup.sites.isEmpty())
    }

    @Test
    fun brokenEntriesAreSkippedAndTheRestIsKept() {
        val good = """{"id":"acme_one","model":"One","tier":"pro","platform":"Win32","cores":[8],"memory":[8],"screens":[{"width":1920,"height":1080,"ratio":1.0}],"gpu":"ANGLE (Intel, Intel(R) UHD Graphics 620 Direct3D11 vs_5_0 ps_5_0, D3D11)"}"""
        fun doc(vararg entries: String) = """{"format":"umbra-devices","version":1,"brand":"Acme","devices":[${entries.joinToString(",")}]}"""
        assertEquals(1, GhostDevices.parse(doc(good)).size)
        assertEquals(1, GhostDevices.parse(doc(good, good.replace("acme_one", "ab"))).size)
        assertEquals(1, GhostDevices.parse(doc(good, good.replace("\"pro\"", "\"gold\"").replace("acme_one", "acme_two"))).size)
        assertEquals(1, GhostDevices.parse(doc(good, good.replace("Win32", "Linux armv81").replace("acme_one", "acme_two"))).size)
        assertEquals(1, GhostDevices.parse(doc(good, good.replace("\"cores\":[8]", "\"cores\":[99]").replace("acme_one", "acme_two"))).size)
        assertEquals(1, GhostDevices.parse(doc(good, good.replace("\"memory\":[8]", "\"memory\":[16]").replace("acme_one", "acme_two"))).size)
        assertEquals(1, GhostDevices.parse(doc(good, good.replace("\"width\":1920", "\"width\":400").replace("acme_one", "acme_two"))).size)
        assertEquals(1, GhostDevices.parse(doc(good, good.replace("ANGLE (Intel", "(Intel").replace("acme_one", "acme_two"))).size)
        assertEquals(1, GhostDevices.parse(doc(good, good.replace("acme_one", "win_laptop"))).size)
        assertEquals(1, GhostDevices.parse(doc(good, good.replace("acme_one", "random"))).size)
        assertEquals(2, GhostDevices.parse(doc(good, good.replace("acme_one", "acme_two"))).size)
    }

    @Test
    fun aFileOfTheWrongKindGivesNothing() {
        assertTrue(GhostDevices.parse("not json").isEmpty())
        assertTrue(GhostDevices.parse("""{"format":"other","version":1,"brand":"A","devices":[]}""").isEmpty())
        assertTrue(GhostDevices.parse("""{"format":"umbra-devices","version":2,"brand":"A","devices":[]}""").isEmpty())
        assertTrue(GhostDevices.parse("""{"format":"umbra-devices","version":1,"brand":"","devices":[]}""").isEmpty())
    }

    @Test
    fun twoFilesWithTheSameIdKeepTheFirst() {
        val a = texts.first()
        assertEquals(GhostDevices.parse(a).size, GhostDevices.merge(listOf(a, a)).size)
    }

    @Test
    fun lookupWithoutAnIdFindsNothing() {
        assertNull(GhostDevices.find(""))
        assertNull(GhostDevices.find("nope"))
        assertNotNull(GhostPresets.find(GhostDevices.all.first().id))
    }
}
