package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayReqTest {
    private val h = Harness()

    private fun macro(): Macro = requestsMacro(
        rawReq("GET", "/api/init"),
        rawReq("POST", "/api/save") { put("b", JSONArray().put(metaBinding("h", "x-csrf-token"))) },
        rawReq("DELETE", "/api/x"),
    )

    @Test
    fun aV1FileStillDecodesAsAClicksMacro() {
        val text = JSONObject().put("format", "0x00-replay").put("version", 1).put(
            "macros",
            JSONArray().put(ReplayJson.encodeOne(sampleMacro(), true)),
        ).toString()
        val back = ReplayJson.decode(text)!!.single()
        assertEquals(MacroKind.UI, back.kind)
        assertTrue(back.reqs.isEmpty())
    }

    @Test
    fun aV2RoundTripKeepsKindRequestsAndGap() {
        val src = macro().copy(minGap = 700)
        val back = ReplayJson.decode(ReplayJson.encode(listOf(src), true))!!.single()
        assertEquals(MacroKind.REQUESTS, back.kind)
        assertEquals(700, back.minGap)
        assertEquals(3, back.reqs.size)
    }

    @Test
    fun anExportWithoutBodiesDropsBodiesAndPreviews() {
        val src = requestsMacro(rawReq("POST", "/api/a") { put("bk", "json").put("bd", "{\"a\":1}").put("pv", "preview") })
        val text = ReplayJson.encode(listOf(src), false)
        assertFalse(text.contains("preview"))
        assertFalse(text.contains("\"bd\""))
        assertTrue(ReplayJson.encode(listOf(src), true).contains("preview"))
    }

    @Test
    fun secretValuesNeverReachTheExport() {
        val src = requestsMacro(
            rawReq("POST", "/api/a") {
                put("h", JSONObject().put("authorization", "Bearer sekret-value-123").put("cookie", "sid=abc").put("x-csrf-token", "tok-value-123456"))
                put("bk", "json").put("bd", "{\"password\":\"hunter2hunter2\",\"title\":\"hi\"}")
            },
        )
        val text = ReplayJson.encode(listOf(src), true)
        listOf("sekret-value", "sid=abc", "tok-value-123456", "hunter2").forEach { assertFalse(it, text.contains(it)) }
    }

    @Test
    fun importedRequestsStartDisabledAndForeignHostsAreRefused() {
        val src = requestsMacro(rawReq("GET", "/api/a"), rawReq("GET", "/x", host = "evil.com"))
        val text = ReplayJson.encode(listOf(src), true)
        val back = ReplayJson.decode(text, setOf("a.com"))!!.single()
        assertTrue(back.reqs.none { it.enabled })
        assertEquals("foreign", back.reqs[1].data.optString("why"))
    }

    @Test
    fun aPaymentPageRequestIsBlocked() {
        val m = requestsMacro(rawReq("POST", "/checkout/pay"))
        assertEquals(ReqState.CANT, ReplayReqOps.status(m.reqs[0], 0).state)
    }

    @Test
    fun statusClassificationFollowsBindingsAndHolds() {
        val m = macro()
        assertEquals(ReqState.READY, ReplayReqOps.status(m.reqs[0], 0).state)
        assertEquals(ReqState.LIVE, ReplayReqOps.status(m.reqs[1], 0).state)
        val manual = requestsMacro(rawReq("POST", "/p") { put("b", JSONArray().put(JSONObject().put("w", "j").put("n", "password").put("s", JSONObject().put("k", "input").put("n", "password").put("man", 1)))) })
        assertEquals(ReqState.MANUAL, ReplayReqOps.status(manual.reqs[0], 0).state)
        val held = requestsMacro(rawReq("POST", "/p") { put("nat", "unsignable:x-s").put("c", 0) })
        assertEquals(ReqState.NATIVE, ReplayReqOps.status(held.reqs[0], 1).state)
        assertEquals(ReqState.CANT, ReplayReqOps.status(held.reqs[0], 0).state)
    }

    @Test
    fun editsChangeBodyEnabledAndDelete() {
        val m = requestsMacro(rawReq("POST", "/a") { put("bk", "json").put("bd", "{\"a\":1}") }, rawReq("GET", "/b"))
        val edited = ReplayReqOps.setBody(m, 0, "{\"a\":2}")
        assertEquals("{\"a\":2}", edited.reqs[0].data.getString("bd"))
        assertFalse(ReplayReqOps.setEnabled(m, 1, false).reqs[1].enabled)
        val gone = ReplayReqOps.delete(m, 0)
        assertEquals(1, gone.reqs.size)
        assertEquals(0, gone.reqs[0].id)
    }

    @Test
    fun aRequiredRequestIsReportedBeforeItIsDisabled() {
        val m = requestsMacro(rawReq("GET", "/init"), rawReq("POST", "/use") { put("dep", JSONArray().put(0)) })
        assertEquals(listOf(1), ReplayReqOps.requiredBy(m.reqs, 0))
    }

    @Test
    fun switchingKindNeedsDataForThatMode() {
        val m = macro()
        assertFalse(ReplayReqOps.canSwitch(m, MacroKind.UI))
        assertEquals(MacroKind.REQUESTS, ReplayReqOps.switchTo(m, MacroKind.UI).kind)
        assertTrue(ReplayReqOps.canSwitch(sampleMacro(), MacroKind.UI))
    }

    @Test
    fun thePlanCountsStatesChangingRequestsAndForeignHosts() {
        val plan = ReplayReqPlan.build(macro(), setOf("a.com"))
        assertEquals(3, plan.total)
        assertEquals(2, plan.changing)
        assertEquals(1, plan.counts[ReqState.LIVE])
        assertTrue(plan.foreign.isEmpty())
        assertEquals("GET a.com/api/init", plan.first[0])
        val foreign = ReplayReqPlan.build(macro(), setOf("b.com"))
        assertEquals(listOf("a.com"), foreign.foreign)
    }

    @Test
    fun playReqIsSentWithTheOptionsAndOnlyAllowedHosts() {
        h.session.play(macro())
        val cmd = h.page.sent.first { it.optString("cmd") == "playReq" }
        assertEquals(3, cmd.getJSONArray("reqs").length())
        assertEquals(300, cmd.getJSONObject("opts").getInt("minGap"))
        assertEquals("auto", cmd.getJSONObject("opts").getString("mode"))
    }

    @Test
    fun progressAndResultsDriveTheIndicator() {
        h.session.play(macro())
        h.say("reqProg") { put("i", 1).put("n", 3) }
        h.say("reqDid") { put("i", 1).put("s", 204).put("ms", 9) }
        assertEquals(ReplayMode.PLAYING, h.events.ui.mode)
        assertEquals(204, h.events.ui.status)
        assertEquals(MacroKind.REQUESTS, h.events.ui.kind)
        h.say("reqDone") { put("n", 3) }
        assertEquals(ReplayMode.DONE, h.events.ui.mode)
    }

    @Test
    fun aHelloReplaysFromTheRightRequestAfterAPageLoad() {
        h.session.play(macro())
        h.say("reqProg") { put("i", 1).put("n", 3) }
        h.say("hello") { put("url", "https://a.com/") }
        val plays = h.page.sent.filter { it.optString("cmd") == "playReq" }
        assertEquals(2, plays.size)
        assertEquals(2, plays.last().getInt("from"))
    }

    @Test
    fun aMismatchedStatusFailsWithTheCode() {
        h.session.play(macro())
        h.say("reqFail") { put("i", 0).put("why", "status").put("s", 500) }
        assertEquals(ReplayMode.FAILED, h.events.ui.mode)
        assertEquals("status", h.events.ui.failWhy)
        assertEquals(500, h.events.ui.failStatus)
    }

    @Test
    fun aManualValuePausesNamesTheFieldAndResumes() {
        h.session.play(macro())
        h.say("reqManual") { put("i", 1).put("field", "password") }
        assertEquals(ReplayMode.PAUSED, h.events.ui.mode)
        assertEquals("password", h.events.ui.field)
        h.session.resume()
        assertEquals("resume", h.page.sent.last().getString("cmd"))
    }

    @Test
    fun aChallengePausesAndASessionExpiryFailsWithItsReason() {
        h.session.play(macro())
        h.say("reqManual") { put("i", 0).put("field", "challenge") }
        assertEquals("challenge", h.events.ui.field)
        h.say("reqFail") { put("i", 0).put("why", "session") }
        assertEquals("session", h.events.ui.failWhy)
        h.session.resume()
        assertEquals("playReq", h.page.sent.last().getString("cmd"))
        assertEquals(0, h.page.sent.last().getInt("from"))
    }

    @Test
    fun recordingRequestsSendsRecReqAndCollectsThem() {
        h.session.startRecording("https://a.com/", MacroKind.REQUESTS)
        assertTrue("recReq" in h.page.commands())
        h.say("req") { put("r", rawReq("GET", "/api/a")) }
        h.say("req") { put("r", rawReq("GET", "/api/b", host = "evil.com")) }
        assertEquals(2, h.events.ui.recordedReqs)
        h.session.stopRecording()
        assertTrue("stopReq" in h.page.commands())
        h.say("recStopped")
        h.say("recStopped")
        val draft = h.events.drafts.single()
        assertEquals(MacroKind.REQUESTS, draft.kind)
        assertNotNull(draft.reqs.firstOrNull())
        assertNull(draft.reqs.firstOrNull { ReplayReqOps.host(it) == "evil.com" && it.enabled })
    }

    @Test
    fun theKindAndRequestsArePersistedAndListedWithoutBodies() {
        val store = ReplayStore(FakePrefs()) { 5L }
        val saved = store.save(macro())
        val found = store.find(saved.id)!!
        assertEquals(MacroKind.REQUESTS, found.kind)
        assertEquals(3, found.reqs.size)
        val listed = store.list("a.com").single()
        assertEquals(MacroKind.REQUESTS, listed.kind)
        assertEquals(3, listed.reqCount)
    }

    @Test
    fun aPageElementBindingKeepsOnlyTheSelectorAndAttribute() {
        val dom = JSONObject().put("k", "dom").put("n", "#card > span").put("a", "text").put("v", "leaked-value")
        val m = requestsMacro(rawReq("POST", "/api/rate") { put("b", JSONArray().put(JSONObject().put("w", "j").put("n", "name").put("s", dom))) })
        val source = m.reqs[0].data.getJSONArray("b").getJSONObject(0).getJSONObject("s")
        assertEquals("dom", source.getString("k"))
        assertEquals("#card > span", source.getString("n"))
        assertEquals("text", source.getString("a"))
        assertFalse(source.has("v"))
        val view = ReplayReqOps.bindingViews(m.reqs[0]).single()
        assertEquals(BindState.BOUND, view.state)
        assertEquals("dom:#card > span@text", view.source)
    }

    @Test
    fun aPageElementBindingWithoutAnAttributeBecomesManual() {
        val dom = JSONObject().put("k", "dom").put("n", "#card")
        val m = requestsMacro(rawReq("POST", "/api/rate") { put("b", JSONArray().put(JSONObject().put("w", "j").put("n", "name").put("s", dom))) })
        assertEquals(ReqState.MANUAL, ReplayReqOps.status(m.reqs[0], 0).state)
    }
}
