package com.zerox00.browser.replay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayExtractTest {
    private fun macro(): Macro = requestsMacro(
        rawReq("GET", "/api/list"),
        rawReq("POST", "/api/vote") { put("bk", "form").put("bd", "winner=1&login_pass=x") },
    )

    private val rule = ExtractRule(0, "html", "id=\"", "\"", "random")

    @Test
    fun secretFieldsAreNotOffered() {
        assertEquals(listOf("winner"), ReplayExtract.fields(macro().reqs[1]).map { it.name })
    }

    @Test
    fun aRuleBecomesABindingThatSurvivesCleaning() {
        val out = ReplayExtract.set(macro(), 1, SendField("f", "winner"), rule)
        val stored = ReplayReqJson.stored(ReplayReqJson.encode(out.reqs, true))
        val binds = stored[1].data.getJSONArray("b")
        val source = (0 until binds.length()).map { binds.getJSONObject(it) }.first { it.getString("n") == "winner" }.getJSONObject("s")
        assertEquals("random", source.getString("pk"))
        assertEquals("id=\"", source.getString("bf"))
        assertEquals(listOf(0), ReplayReqOps.deps(stored[1]))
    }

    @Test
    fun aLaterRequestCannotBeTheSource() {
        val start = macro()
        assertTrue(ReplayExtract.set(start, 1, SendField("f", "winner"), rule.copy(from = 1)) === start)
    }
}
