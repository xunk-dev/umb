package com.zerox00.browser.replay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayCompareTest {
    private fun run(item: String, stamp: String, extra: Boolean = false, key: String = "k1"): Macro {
        val reqs = mutableListOf(
            rawReq("GET", "/api/list") { put("pv", "{\"success\":true,\"items\":[{\"id\":\"$item\"}]}") },
            rawReq("POST", "/api/items/$item/like?t=$stamp&lang=en") {
                put("bk", "form").put("bd", "item_id=$item&note=$key&user_pass=$key")
            },
        )
        if (extra) reqs += rawReq("GET", "/api/promo")
        return requestsMacro(*reqs.toTypedArray())
    }

    private val first = run("9001234567", "1790000000000", extra = true)
    private val report = ReplayCompare.run(first, run("9007654321", "1790000999000", key = "k2"))

    private fun find(where: String, name: String): Finding = report.findings.first { it.where == where && it.name == name }

    @Test
    fun aChangedValueIsLinkedToTheResponseThatHeldItBothTimes() {
        val finding = find("f", "item_id")
        assertEquals(FindKind.LINK, finding.kind)
        assertEquals("items.0.id", finding.source?.getString("p"))
    }

    @Test
    fun anIdInsideThePathIsLinkedToo() {
        assertEquals(FindKind.LINK, find("p", "3").kind)
    }

    @Test
    fun timestampsAreGeneratedAndUnexplainedValuesAreReported() {
        assertEquals("ms", find("q", "t").source?.getString("f"))
        assertEquals(FindKind.UNKNOWN, find("f", "note").kind)
    }

    @Test
    fun secretsAndStableValuesAreIgnored() {
        assertFalse(report.findings.any { it.name == "user_pass" || it.name == "lang" })
    }

    @Test
    fun extraRequestsAreOnlySuggested() {
        val skip = report.findings.single { it.kind == FindKind.SKIP }
        assertEquals(2, skip.id)
        assertFalse(skip.advised)
    }

    @Test
    fun appliedFixesSurviveCleaning() {
        val out = ReplayCompare.apply(first, report.findings.filter { it.advised })
        val stored = ReplayReqJson.stored(ReplayReqJson.encode(out.reqs, true))
        val binds = stored[1].data.getJSONArray("b")
        val where = (0 until binds.length()).map { binds.getJSONObject(it).getString("w") }
        assertTrue(where.containsAll(listOf("q", "f", "p")))
        assertEquals(listOf(0), ReplayReqOps.deps(stored[1]))
        assertTrue(stored[0].data.has("ex"))
    }

    @Test
    fun markersWorkWhenThePreviewIsCutOff() {
        val pair = { token: String ->
            val source = rawReq("GET", "/a") { put("pv", "{\"form\":{\"ticket\":\"$token\",\"rest\":\"cut") }
            val send = rawReq("POST", "/b") { put("bk", "form").put("bd", "ref=$token") }
            requestsMacro(source, send)
        }
        val found = ReplayCompare.run(pair("abc12345"), pair("zzz98765")).findings.single { it.name == "ref" }
        assertEquals(FindKind.LINK, found.kind)
        assertEquals("\"", found.source?.getString("af"))
    }
}
