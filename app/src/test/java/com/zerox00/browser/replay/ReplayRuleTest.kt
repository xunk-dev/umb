package com.zerox00.browser.replay

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReplayRuleTest {
    @Test
    fun anIncompleteRuleIsDropped() {
        assertNull(ReplayRule.clean(JSONObject().put("k", "eq").put("v", "1")))
        assertNull(ReplayRule.clean(JSONObject().put("k", "has").put("v", "")))
        assertNull(ReplayRule.clean(JSONObject().put("k", "regex").put("v", "1")))
    }

    @Test
    fun aRuleSurvivesCleaningTheMacro() {
        val rule = JSONObject().put("k", "eq").put("p", "status").put("v", "1")
        val macro = requestsMacro(rawReq("POST", "/api/save") { put("ex", rule) })
        assertEquals("1", macro.reqs[0].data.getJSONObject("ex").getString("v"))
    }

    @Test
    fun theSuggestionPrefersTheErrorFlag() {
        val found = ReplayRule.suggest("""{"error":false,"url":"x"}""")!!
        assertEquals("error", found.getString("p"))
        assertEquals("false", found.getString("v"))
    }
}
