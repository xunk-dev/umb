package com.zerox00.browser.replay

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayCondTest {
    private fun cond(kind: String, sel: String = "#late", text: String = ""): JSONObject =
        JSONObject().put("k", kind).put("sel", sel).put("text", text)

    @Test
    fun aConditionKeepsItsKindSelectorAndText() {
        val out = ReplayDyn.cond(cond("notext", "h1", "Sold out"))!!
        assertEquals("notext", out.getString("k"))
        assertEquals("Sold out", out.getString("text"))
        assertEquals("", ReplayDyn.cond(cond("visible"))!!.optString("text"))
    }

    @Test
    fun aConditionWithoutItsTargetOrWithAnUnknownKindIsDropped() {
        assertNull(ReplayDyn.cond(cond("visible", sel = "")))
        assertNull(ReplayDyn.cond(cond("text", text = "")))
        assertNull(ReplayDyn.cond(cond("eval")))
        assertNull(ReplayDyn.cond(null))
    }

    @Test
    fun aStepConditionSurvivesStorageAndImport() {
        val m = ReplayDynOps.setStepCond(sampleMacro(), 0, cond("visible"))
        val text = ReplayJson.encode(listOf(m), true)
        assertEquals("#late", ReplayJson.decode(text)!!.single().steps[0].data.getJSONObject("cd").getString("sel"))
        assertEquals("#late", ReplayJson.decode(text, setOf("a.com"))!!.single().steps[0].data.getJSONObject("cd").getString("sel"))
        assertNull(ReplayDynOps.setStepCond(m, 0, null).steps[0].data.optJSONObject("cd"))
    }

    @Test
    fun aRequestConditionSurvivesStorageAndCanBeRemoved() {
        val src = requestsMacro(rawReq("GET", "/api/a"), rawReq("POST", "/api/b"))
        val set = ReplayDynOps.setReqCond(src, 1, cond("gone"))
        val back = ReplayJson.decode(ReplayJson.encode(listOf(set), true))!!.single()
        assertEquals("gone", back.reqs[1].data.getJSONObject("cd").getString("k"))
        assertTrue(ReplayDynOps.setReqCond(set, 1, null).reqs[1].data.optJSONObject("cd") == null)
    }

    @Test
    fun thePlayCommandCarriesTheConditionToThePage() {
        val h = Harness()
        val set = ReplayDynOps.setReqCond(requestsMacro(rawReq("GET", "/api/a")), 0, cond("visible"))
        h.session.play(set)
        val cmd = h.page.sent.last { it.optString("cmd") == "playReq" }
        assertEquals("visible", cmd.getJSONArray("reqs").getJSONObject(0).getJSONObject("cd").getString("k"))
    }
}
