package com.zerox00.browser.replay

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayRecordingTest {
    private val h = Harness()
    private val click = JSONObject().put("t", "click").put("d", 5).put("sel", sel("go"))

    private fun begin() {
        h.session.startRecording("https://a.com/")
    }

    @Test
    fun recordingStartsFreshAndReportsTheCount() {
        begin()
        val cmd = h.page.sent.last()
        assertEquals("rec", cmd.getString("cmd"))
        assertFalse(cmd.getBoolean("cont"))
        assertEquals(ReplayMode.RECORDING, h.events.ui.mode)
    }

    @Test
    fun stepsAndNetEntriesAreCollectedUntilRecStopped() {
        begin()
        h.say("step") { put("s", click) }
        h.say("net") { put("n", JSONObject().put("m", "GET").put("u", "https://a.com/api").put("s", 200).put("ms", 12)) }
        assertEquals(1, h.events.ui.recorded)
        h.session.stopRecording()
        assertEquals("stopRec", h.page.sent.last().getString("cmd"))
        assertEquals(1500L, h.events.armed.last().first)
        h.say("recStopped")
        val draft = h.events.drafts.single()
        assertEquals(1, draft.steps.size)
        assertEquals(200, draft.net.single().status)
        assertEquals("https://a.com/", draft.startUrl)
        assertEquals(ReplayMode.IDLE, h.events.ui.mode)
    }

    @Test
    fun theStopTimeoutFinishesWithoutAnAnswer() {
        begin()
        h.say("step") { put("s", click) }
        h.session.stopRecording()
        h.expireLast()
        assertEquals(1, h.events.drafts.single().steps.size)
    }

    @Test
    fun anOldTimeoutTokenIsIgnored() {
        begin()
        h.session.stopRecording()
        val old = h.events.armed.last().second
        h.say("recStopped")
        h.session.expire(old)
        assertEquals(1, h.events.drafts.size)
    }

    @Test
    fun aQuietPageChangeAddsANavStepAndContinuesRecording() {
        begin()
        h.now = 100
        h.say("step") { put("s", click) }
        h.now = 5000
        h.say("hello") { put("url", "https://a.com/next") }
        val nav = h.events.ui.recorded
        assertEquals(2, nav)
        val cmd = h.page.sent.last()
        assertTrue(cmd.getBoolean("cont"))
        assertEquals(2, cmd.getInt("count"))
        h.session.stopRecording()
        h.say("recStopped")
        val step = h.events.drafts.single().steps.last()
        assertEquals("nav", step.type)
        assertEquals("https://a.com/next", step.data.getString("url"))
        assertEquals(4900, step.delay)
    }

    @Test
    fun aPageChangeRightAfterAStepIsTheStepsOwnNavigation() {
        begin()
        h.now = 100
        h.say("step") { put("s", click) }
        h.now = 900
        h.say("hello") { put("url", "https://a.com/next") }
        assertEquals(1, h.events.ui.recorded)
        assertEquals(1, h.page.sent.last().getInt("count"))
    }

    @Test
    fun theSameDocumentAddsNoNavStep() {
        begin()
        h.now = 9000
        h.say("hello") { put("url", "https://a.com") }
        assertEquals(0, h.events.ui.recorded)
    }

    @Test
    fun aHelloWhileStoppingEndsTheRecording() {
        begin()
        h.say("step") { put("s", click) }
        h.session.stopRecording()
        h.say("hello") { put("url", "https://a.com/x") }
        assertEquals(1, h.events.drafts.size)
        assertEquals(ReplayMode.IDLE, h.events.ui.mode)
    }

    @Test
    fun unknownStepTypesAndStepsOutsideRecordingAreDropped() {
        h.say("step") { put("s", click) }
        begin()
        h.say("step") { put("s", JSONObject().put("t", "bogus").put("d", 1)) }
        assertEquals(0, h.events.ui.recorded)
    }

    @Test
    fun visitedHostsAreKept() {
        begin()
        h.say("hello") { put("url", "https://shop.a.com/y") }
        h.session.stopRecording()
        h.say("recStopped")
        assertTrue("shop.a.com" in h.events.drafts.single().hosts)
    }
}
