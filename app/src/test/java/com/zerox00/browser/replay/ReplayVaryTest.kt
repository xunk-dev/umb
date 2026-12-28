package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayVaryTest {
    private val h = Harness()

    private fun range(name: String = "rating", lo: Long = 1, hi: Long = 5): JSONObject =
        JSONObject().put("w", "j").put("n", name).put("m", "range").put("lo", lo).put("hi", hi)

    private fun rated(vararg vary: JSONObject): Macro =
        requestsMacro(rawReq("POST", "/api/rate") { put("vy", JSONArray(vary.toList())) })

    @Test
    fun aRangeDecodesAndKeepsItsBounds() {
        val out = ReplayDyn.vary(JSONArray().put(range()))
        assertEquals(1, out.length())
        assertEquals(1L, out.getJSONObject(0).getLong("lo"))
        assertEquals(5L, out.getJSONObject(0).getLong("hi"))
    }

    @Test
    fun aBackwardsOrHugeRangeIsDropped() {
        assertEquals(0, ReplayDyn.vary(JSONArray().put(range(lo = 5, hi = 1))).length())
        assertEquals(0, ReplayDyn.vary(JSONArray().put(range(hi = 99_999_999_999L))).length())
    }

    @Test
    fun aListKeepsOnlyNonEmptyValuesUpToTheLimit() {
        val vals = JSONArray()
        vals.put("")
        (0 until 80).forEach { vals.put("v$it") }
        val item = JSONObject().put("w", "j").put("n", "mood").put("m", "list").put("vals", vals)
        val kept = ReplayDyn.vary(JSONArray().put(item)).getJSONObject(0).getJSONArray("vals")
        assertTrue(kept.length() in 1..ReplayDyn.MAX_LIST)
        assertEquals("v0", kept.getString(0))
    }

    @Test
    fun aRuleNeedsAPageSelectorAMatchTextAndAValue() {
        val ok = JSONObject().put("w", "j").put("n", "side").put("m", "rule").put("sel", ".name").put("has", "Ana").put("yes", "A").put("no", "B")
        val out = ReplayDyn.vary(JSONArray().put(ok)).getJSONObject(0)
        assertEquals("text", out.getString("a"))
        assertEquals("B", out.getString("no"))
        val bad = JSONObject(ok.toString()).put("has", "")
        assertEquals(0, ReplayDyn.vary(JSONArray().put(bad)).length())
    }

    @Test
    fun anUnknownModeOrPlaceIsDropped() {
        assertEquals(0, ReplayDyn.vary(JSONArray().put(range().put("m", "eval"))).length())
        assertEquals(0, ReplayDyn.vary(JSONArray().put(range().put("w", "x"))).length())
    }

    @Test
    fun aSecretFieldCannotBeVaried() {
        assertEquals(0, ReplayDyn.vary(JSONArray().put(range(name = "password"))).length())
        assertEquals(0, ReplayDyn.vary(JSONArray().put(range(name = "card_number"))).length())
    }

    @Test
    fun onlyTheFirstRulesAreKept() {
        val many = JSONArray()
        (0 until 40).forEach { many.put(range(name = "r$it")) }
        assertEquals(ReplayDyn.MAX_VARY, ReplayDyn.vary(many).length())
    }

    @Test
    fun varyRulesSurviveStorageAndExportAsData() {
        val src = rated(range())
        val back = ReplayJson.decode(ReplayJson.encode(listOf(src), true))!!.single()
        assertEquals(1, ReplayDynOps.varyList(back.reqs[0]).size)
        assertEquals("rating = 1..5", ReplayDynOps.varyLine(ReplayDynOps.varyList(back.reqs[0])[0]))
    }

    @Test
    fun aFieldAddedInTheEditorIsCleanedBeforeItIsStored() {
        val src = requestsMacro(rawReq("POST", "/api/rate"))
        val added = ReplayDynOps.addVary(src, 0, ReplayDynOps.varyItem("j", " rating ", "range", "1", "5", "", ""))
        val list = ReplayDynOps.varyList(added.reqs[0])
        assertEquals("rating", list.single().getString("n"))
        val bad = ReplayDynOps.addVary(src, 0, ReplayDynOps.varyItem("j", "rating", "range", "x", "5", "", ""))
        assertTrue(ReplayDynOps.varyList(bad.reqs[0]).isEmpty())
        assertTrue(ReplayDynOps.varyList(ReplayDynOps.removeVary(added, 0, 0).reqs[0]).isEmpty())
    }

    @Test
    fun thePlayCommandCarriesTheRulesByRequestId() {
        h.session.play(rated(range()))
        val cmd = h.page.sent.last { it.optString("cmd") == "playReq" }
        assertEquals(1, cmd.getJSONObject("vary").getJSONArray("0").length())
    }

    @Test
    fun noVaryMeansAnEmptyMap() {
        h.session.play(requestsMacro(rawReq("GET", "/api/a")))
        val cmd = h.page.sent.last { it.optString("cmd") == "playReq" }
        assertFalse(cmd.getJSONObject("vary").keys().hasNext())
    }

    @Test
    fun aWaitSpecNeedsItsTargetAndKeepsATimeoutInRange() {
        assertNull(ReplayDyn.wait(JSONObject().put("k", "visible")))
        val ok = ReplayDyn.wait(JSONObject().put("k", "text").put("sel", ".a").put("text", "x").put("to", 999_999))!!
        assertEquals(60_000, ok.getInt("to"))
        assertNull(ReplayDyn.wait(JSONObject().put("k", "region").put("sig", JSONArray().put(1))))
    }

    @Test
    fun aWaitOnAStepSurvivesAnImportRoundTrip() {
        val wait = JSONObject().put("k", "visible").put("sel", "#next").put("to", 5000)
        val m = ReplayDynOps.setStepWait(sampleMacro(), 0, wait)
        val back = ReplayJson.decode(ReplayJson.encode(listOf(m), true), setOf("a.com"))!!.single()
        assertEquals("#next", back.steps[0].data.getJSONObject("wu").getString("sel"))
        assertNull(ReplayDynOps.setStepWait(m, 0, null).steps[0].data.optJSONObject("wu"))
    }

    @Test
    fun aPageElementBindingKeepsTheSelectorAndAttributeButNeverTheValue() {
        val bind = JSONObject().put("w", "j").put("n", "charId")
            .put("s", JSONObject().put("k", "dom").put("n", "#hero").put("a", "data-id").put("v", "char-998877").put("val", "char-998877"))
        val src = requestsMacro(rawReq("POST", "/api/pick") { put("b", JSONArray().put(bind)) })
        val text = ReplayJson.encode(listOf(src), true)
        assertFalse(text.contains("char-998877"))
        assertTrue(text.contains("data-id"))
        assertEquals("dom:#hero@data-id", ReplayReqOps.bindingViews(src.reqs[0]).single().source)
    }
}
