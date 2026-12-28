package com.zerox00.browser.replay

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ReplayBranchTest {
    private fun spec(action: String, to: Int) = JSONObject().put("k", "eq").put("p", "status").put("v", "2").put("do", action).put("to", to)

    private fun macro(): Macro = requestsMacro(
        rawReq("POST", "/api/duel") { put("br", spec("run", 2)) },
        rawReq("GET", "/api/other"),
        rawReq("POST", "/api/refill"),
    )

    @Test
    fun aSkipMustGoForward() {
        assertNull(ReplayBranch.clean(spec("skip", 1), 1))
        assertNull(ReplayBranch.clean(spec("jump", 2), 0))
    }

    @Test
    fun deletingARequestMovesTheTarget() {
        assertEquals(1, ReplayReqOps.delete(macro(), 1).reqs[0].data.getJSONObject("br").getInt("to"))
        assertFalse(ReplayReqOps.delete(macro(), 2).reqs[0].data.has("br"))
    }
}
