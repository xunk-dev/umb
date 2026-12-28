package com.zerox00.browser.ghost

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GhostProfileTest {
    @Test
    fun offProducesNothing() {
        assertEquals("", GhostProfile(on = false, name = "Laptop").script())
        assertNull(GhostProfile(on = false, agent = "x").agentOverride())
    }

    @Test
    fun onWithNothingSetProducesNothing() {
        assertEquals("", GhostProfile(on = true).script())
    }

    @Test
    fun onlyFilledFieldsAreSent() {
        val script = GhostProfile(on = true, name = "My PC", cores = 8, lang = "ar-PS").script()
        assertTrue(script.contains("name:\"My PC\""))
        assertTrue(script.contains("cores:8"))
        assertTrue(script.contains("lang:\"ar-PS\""))
        assertTrue(!script.contains("platform"))
        assertTrue(!script.contains("memory"))
    }

    @Test
    fun rtcAloneIsEnough() {
        assertEquals("self.__mxGhost={rtc:true,mark:true};\n", GhostProfile(on = true, rtc = true).script())
    }

    @Test
    fun rtcBlockIsSent() {
        assertEquals("self.__mxGhost={rtcBlock:true,mark:true};\n", GhostProfile(on = true, rtcBlock = true).script())
    }

    @Test
    fun noiseSendsItsSeed() {
        assertEquals("self.__mxGhost={noise:true,seed:42,mark:true};\n", GhostProfile(on = true, noise = true, seed = 42).script())
        assertEquals("", GhostProfile(on = true, seed = 42).script())
    }

    @Test
    fun badValuesAreDropped() {
        val clean = GhostProfile(
            on = true, platform = "Amiga", cores = 400, memory = 3.0, width = 10, height = 99999, lang = "<script>",
        ).clean()
        assertEquals("", clean.platform)
        assertEquals(0, clean.cores)
        assertEquals(0.0, clean.memory, 0.0)
        assertEquals(0, clean.width)
        assertEquals(0, clean.height)
        assertEquals("", clean.lang)
    }

    @Test
    fun namesCannotBreakOutOfTheScript() {
        val script = GhostProfile(on = true, name = "a\"b\\c\nd").script()
        assertTrue(script.startsWith("self.__mxGhost={name:\"a\\\"b\\\\cd\""))
    }

    @Test
    fun systemSendsItsClientHints() {
        val script = GhostProfile(on = true, platform = "Win32").script()
        assertTrue(script.contains("hints:{platformVersion:\"10.0.0\",architecture:\"x86\",bitness:\"64\",model:\"\"}"))
    }

    @Test
    fun acceptLanguageFollowsTheLanguage() {
        assertEquals("ar-PS,ar;q=0.9", GhostProfile(on = true, lang = "ar-PS").acceptLanguage())
        assertEquals("en", GhostProfile(on = true, lang = "en").acceptLanguage())
        assertNull(GhostProfile(on = false, lang = "en").acceptLanguage())
        assertNull(GhostProfile(on = true).acceptLanguage())
    }

    @Test
    fun proxyKeepsWebRtcOnRelayOnlyWithOrWithoutTheGhost() {
        assertEquals("self.__mxGhost={rtcRelay:true,only:'rtc'};\n", GhostProfile().script(proxied = true))
        assertEquals(true, GhostProfile(on = true, lang = "en").script(proxied = true).contains("rtcRelay:true"))
        assertEquals(true, GhostProfile(on = true, rtcBlock = true).script(proxied = true).contains("rtcBlock:true"))
        assertEquals("", GhostProfile().script())
    }

    @Test
    fun agentOverrideNeedsTheGhostOn() {
        assertEquals("Mozilla/5.0 X", GhostProfile(on = true, agent = " Mozilla/5.0 X ").agentOverride())
    }

    private val nvidia = "ANGLE (NVIDIA, NVIDIA GeForce RTX 4060 Laptop GPU Direct3D11 vs_5_0 ps_5_0, D3D11)"
    private val apple = "ANGLE (Apple, ANGLE Metal Renderer: Apple M3 Pro, Unspecified Version)"

    @Test
    fun aGraphicsCardIsSentOnlyForAComputerSystem() {
        assertTrue(GhostProfile(on = true, platform = "Win32", gpu = nvidia).script().contains("gpu:\"$nvidia\""))
        assertTrue(!GhostProfile(on = true, platform = "Linux armv81", gpu = nvidia).script().contains("gpu:"))
        assertTrue(!GhostProfile(on = true, gpu = nvidia).script().contains("gpu:"))
    }

    @Test
    fun aGraphicsCardInTheWrongShapeIsDropped() {
        for (text in listOf("RTX 4060", "ANGLE (", "ANGLE (NVIDIA, a\nb)", "ANGLE (, x)", "x".repeat(300))) {
            assertEquals(text, "", GhostProfile(gpu = text).clean().gpu)
        }
        assertEquals(nvidia, GhostProfile(gpu = " $nvidia ").clean().gpu)
    }

    @Test
    fun aGraphicsCardOfAnotherSystemIsFlagged() {
        assertTrue(GhostConflict.GPU_SYSTEM in GhostProfile(platform = "Win32", gpu = apple).conflicts())
        assertTrue(GhostConflict.GPU_SYSTEM in GhostProfile(platform = "MacIntel", gpu = nvidia).conflicts())
        assertTrue(GhostConflict.GPU_SYSTEM !in GhostProfile(platform = "Win32", gpu = nvidia).conflicts())
        assertTrue(GhostConflict.GPU_SYSTEM !in GhostProfile(platform = "MacIntel", gpu = apple).conflicts())
        assertTrue(GhostConflict.GPU_SYSTEM !in GhostProfile(gpu = apple).conflicts())
    }

    @Test
    fun blockingWebRtcWinsOverHidingTheAddress() {
        val script = GhostProfile(on = true, rtc = true, rtcBlock = true).script()
        assertEquals("self.__mxGhost={rtcBlock:true,mark:true};\n", script)
    }

    @Test
    fun changingThePlatformBringsTheAgentAndTheComputerOnlyFieldsAlong() {
        val phone = GhostProfile(on = true, platform = "Linux armv81", agent = GhostHints.PHONE_AGENT)
        val windows = GhostPresets.retarget(phone, "Win32")
        assertEquals(GhostPresets.agentFor("Win32"), windows.agent)
        val back = GhostPresets.retarget(windows.copy(gpu = "ANGLE (X, Y)", hideTouch = true), "Linux armv81")
        assertEquals(GhostHints.PHONE_AGENT, back.agent)
        assertEquals("", back.gpu)
        assertEquals(false, back.hideTouch)
        assertEquals("", GhostPresets.retarget(windows, "").agent)
    }

    @Test
    fun aCustomAgentOfTheSameSystemIsKept() {
        val custom = GhostProfile(on = true, platform = "Win32", agent = "Mozilla/5.0 (Windows NT 11.0) Chrome/1")
        assertEquals(custom.agent, GhostPresets.retarget(custom, "Win32").agent)
    }
}
