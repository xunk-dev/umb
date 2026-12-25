package com.zerox00.browser.replay

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayJsonTest {
    private fun raw(vararg pairs: Pair<String, Any>): JSONObject = JSONObject().apply { pairs.forEach { put(it.first, it.second) } }

    @Test
    fun aMacroSurvivesAnExportAndImportRoundTrip() {
        val macro = sampleMacro(steps = listOf(clickStep("go"), inputStep("q", "hello")), net = listOf(NetEntry("GET", "https://a.com/x", 200, 5)), trusted = true)
        val back = ReplayJson.decode(ReplayJson.encode(listOf(macro)))!!.single()
        assertEquals(2, back.steps.size)
        assertEquals("hello", back.steps[1].data.getString("v"))
        assertEquals("go", back.steps[0].data.getJSONObject("sel").getString("id"))
        assertEquals(NetEntry("GET", "https://a.com/x", 200, 5), back.net.single())
        assertTrue(back.trusted)
        assertEquals(setOf("a.com"), back.hosts)
    }

    @Test
    fun theStoredFormEncodesWithoutTheNetLog() {
        val macro = sampleMacro(net = listOf(NetEntry("GET", "https://a.com/x", 200, 5)))
        assertFalse(ReplayJson.encodeOne(macro, false).has("net"))
        assertTrue(ReplayJson.encodeOne(macro, true).has("net"))
    }

    @Test
    fun aWrongFormatOrANewerVersionIsRejected() {
        assertNull(ReplayJson.decode("not json"))
        assertNull(ReplayJson.decode("""{"format":"other","version":1,"macros":[]}"""))
        assertNull(ReplayJson.decode("""{"format":"0x00-replay","version":9,"macros":[]}"""))
    }

    @Test
    fun aBrokenMacroDoesNotDropTheGoodOnes() {
        val good = ReplayJson.encodeOne(sampleMacro(), true)
        val bad = JSONObject().put("startUrl", "javascript:1").put("steps", org.json.JSONArray())
        val text = JSONObject().put("format", "0x00-replay").put("version", 1).put("macros", org.json.JSONArray().put(bad).put(good)).toString()
        assertEquals(1, ReplayJson.decode(text)!!.size)
    }

    @Test
    fun stepsOfUnknownTypeAreDropped() {
        assertNull(ReplayJson.cleanStep(raw("t" to "eval", "d" to 1)))
        assertNotNull(ReplayJson.cleanStep(raw("t" to "click", "d" to 1)))
    }

    @Test
    fun unknownKeysAreStrippedAndTheDelayIsClamped() {
        val step = ReplayJson.cleanStep(raw("t" to "click", "d" to 999_999_999, "evil" to "x", "k" to "Enter"))!!
        assertEquals(ReplayOps.MAX_DELAY, step.delay)
        assertTrue(!step.data.has("evil"))
        assertEquals("Enter", step.data.getString("k"))
    }

    @Test
    fun aNavStepNeedsAWebUrl() {
        assertNull(ReplayJson.cleanStep(raw("t" to "nav", "d" to 0, "url" to "javascript:alert(1)")))
        assertNull(ReplayJson.cleanStep(raw("t" to "nav", "d" to 0, "url" to "file:///etc/passwd")))
        assertNotNull(ReplayJson.cleanStep(raw("t" to "nav", "d" to 0, "url" to "https://a.com/")))
    }

    @Test
    fun oversizedValuesAndSelectorsAreRejected() {
        assertNull(ReplayJson.cleanStep(raw("t" to "input", "d" to 0, "v" to "x".repeat(2001))))
        assertNull(ReplayJson.cleanStep(raw("t" to "click", "d" to 0, "sel" to JSONObject().put("tx", "y".repeat(4100)))))
        assertNull(ReplayJson.cleanStep(raw("t" to "click", "d" to 0, "sel" to "not an object")))
    }

    @Test
    fun aMacroNeedsAWebStartUrlAndAtLeastOneStep() {
        val steps = org.json.JSONArray().put(raw("t" to "click", "d" to 0))
        assertNull(ReplayJson.decodeOne(raw("startUrl" to "ftp://a.com", "steps" to steps)))
        assertNull(ReplayJson.decodeOne(raw("startUrl" to "https://a.com/", "steps" to org.json.JSONArray())))
        assertEquals("Macro", ReplayJson.decodeOne(raw("startUrl" to "https://a.com/", "steps" to steps))!!.name)
    }

    @Test
    fun theStepAndNetCountsAreCapped() {
        val steps = org.json.JSONArray()
        repeat(ReplayOps.MAX_STEPS + 50) { steps.put(raw("t" to "click", "d" to 0)) }
        val net = org.json.JSONArray()
        repeat(ReplayOps.MAX_NET + 50) { net.put(raw("m" to "GET", "u" to "https://a.com/", "s" to 200, "ms" to 1)) }
        val macro = ReplayJson.decodeOne(raw("startUrl" to "https://a.com/", "steps" to steps, "net" to net))!!
        assertEquals(ReplayOps.MAX_STEPS, macro.steps.size)
        assertEquals(ReplayOps.MAX_NET, macro.net.size)
    }
}
