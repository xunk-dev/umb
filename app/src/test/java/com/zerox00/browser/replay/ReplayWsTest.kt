package com.zerox00.browser.replay

import com.zerox00.browser.R
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayWsTest {
    private val h = Harness()

    private fun frame(dir: String, body: String? = null, url: String = "wss://a.com/live", build: JSONObject.() -> Unit = {}): JSONObject =
        JSONObject().put("m", "WS").put("ws", 1).put("u", url).put("s", 0).put("ms", 0).put("dir", dir).put("page", "https://a.com/")
            .put("bk", if (body == null) "none" else "text").put("h", JSONObject()).put("b", JSONArray())
            .apply { if (body != null) put("bd", body) }.apply(build)

    private fun record(ws: Boolean = true, feed: () -> Unit): Macro {
        h.session.startRecording("https://a.com/", MacroKind.REQUESTS, ws)
        feed()
        h.session.stopRecording()
        h.say("recStopped")
        h.say("recStopped")
        return h.events.drafts.last()
    }

    private fun send(f: JSONObject) = h.say("wsFrame") { put("f", f) }

    @Test
    fun framesAreRecordedInOrderWithTheirDirection() {
        val draft = record {
            send(frame("out", "hello"))
            send(frame("in"))
        }
        assertEquals(listOf("out", "in"), draft.reqs.map { it.data.getString("dir") })
        assertTrue(draft.ws)
        assertTrue(draft.reqs.all { ReplayDyn.isFrame(it.data) })
    }

    @Test
    fun framesAreIgnoredUnlessTheRecordingOptedIn() {
        val draft = record(ws = false) { send(frame("out", "hello")) }
        assertTrue(draft.reqs.isEmpty())
        assertFalse(draft.ws)
    }

    @Test
    fun aSocketOnAnotherSiteIsNeverStored() {
        val draft = record { send(frame("out", "hi", url = "wss://evil.com/live")) }
        assertTrue(draft.reqs.isEmpty())
    }

    @Test
    fun aSocketUrlThatIsNotWsIsDropped() {
        val draft = record { send(frame("out", "hi", url = "ftp://a.com/live")) }
        assertTrue(draft.reqs.isEmpty())
    }

    @Test
    fun theFrameCountIsCappedAt300() {
        val draft = record { repeat(320) { send(frame("out", "m$it")) } }
        assertEquals(ReplayDyn.MAX_FRAMES, draft.reqs.count { ReplayDyn.isFrame(it.data) })
    }

    @Test
    fun aFramePayloadOverTheLimitIsNotKept() {
        val draft = record { send(frame("out", "x".repeat(ReplayOps.MAX_BODY + 10))) }
        val data = draft.reqs.single().data
        assertFalse(data.optBoolean("ok", true))
        assertEquals("big", data.getString("why"))
        assertFalse(data.has("bd"))
    }

    @Test
    fun aBinaryFrameIsMarkedNotReplayable() {
        val draft = record { send(frame("in") { put("ok", false).put("why", "binary") }) }
        val data = draft.reqs.single().data
        assertFalse(data.optBoolean("ok", true))
        assertEquals("binary", data.getString("why"))
    }

    @Test
    fun secretsInAFramePayloadNeverReachTheStoreOrTheExport() {
        val payload = JSONObject().put("password", "hunter2hunter2").put("text", "hi").toString()
        val draft = record { send(frame("out", payload) { put("bk", "json") }) }
        val text = ReplayJson.encode(listOf(draft), true)
        assertFalse(text.contains("hunter2"))
        assertTrue(text.contains("\"ws\""))
    }

    @Test
    fun aFrameKeepsItsPageBindingsAndHasNoHandshakeHeaders() {
        val draft = record {
            send(frame("out", "{\"sid\":\"abc\"}") { put("bk", "json").put("h", JSONObject().put("cookie", "sid=zzz").put("authorization", "Bearer tok-1234567890")) })
        }
        val text = ReplayJson.encode(listOf(draft), true)
        assertFalse(text.contains("sid=zzz"))
        assertFalse(text.contains("tok-1234567890"))
    }

    @Test
    fun theRecordCommandAsksThePageForFrames() {
        h.session.startRecording("https://a.com/", MacroKind.REQUESTS, true)
        val cmd = h.page.sent.last { it.optString("cmd") == "recReq" }
        assertTrue(cmd.getBoolean("ws"))
    }

    @Test
    fun framesStayBlockedUntilTheMacroOptsIn() {
        val m = requestsMacro(frame("out", "hello"))
        val on = m.copy(ws = true)
        assertEquals("ws", ReplayReqOps.guarded(m.reqs[0], setOf("a.com"), m.ws).data.getString("why"))
        assertTrue(ReplayReqOps.guarded(on.reqs[0], setOf("a.com"), on.ws).data.optBoolean("ok", true))
    }

    @Test
    fun theSocketSwitchNeedsAtLeastOneFrame() {
        val none = requestsMacro(rawReq("GET", "/api/a"))
        assertFalse(ReplayDynOps.setWs(none, true).ws)
        val some = requestsMacro(frame("out", "hello"))
        assertTrue(ReplayDynOps.setWs(some, true).ws)
        assertFalse(ReplayDynOps.setWs(ReplayDynOps.setWs(some, true), false).ws)
    }

    @Test
    fun anImportedMacroDoesNotComeBackWithSocketsOn() {
        val src = requestsMacro(frame("out", "hello")).copy(ws = true)
        val text = ReplayJson.encode(listOf(src), true)
        assertTrue(ReplayJson.decode(text)!!.single().ws)
        val imported = ReplayJson.decode(text, setOf("a.com"))!!.single()
        assertFalse(imported.ws)
        assertTrue(imported.reqs.none { it.enabled })
    }

    @Test
    fun aSendFrameCountsAsStateChangingForThePlan() {
        val m = requestsMacro(frame("out", "hello"), frame("in")).copy(ws = true)
        val plan = ReplayReqPlan.build(m, setOf("a.com"))
        assertEquals(1, plan.changing)
        assertEquals(2, plan.total)
    }

    @Test
    fun theSocketDecisionOnlyAppliesToSocketUrls() {
        assertTrue(ReplayDyn.isSocket("wss://a.com/x"))
        assertTrue(ReplayDyn.isSocket("ws://a.com/x"))
        assertFalse(ReplayDyn.isSocket("https://a.com/x"))
    }

    @Test
    fun noLiveSocketPausesWithTheManualReason() {
        h.session.play(requestsMacro(frame("out", "hello")).copy(ws = true))
        h.say("reqManual") { put("i", 0).put("field", "") }
        assertEquals(ReplayMode.PAUSED, h.events.ui.mode)
        assertTrue(h.events.ui.manual)
        assertEquals(R.string.replay_why_nosocket, dynWhyRes("nosocket"))
    }
}
