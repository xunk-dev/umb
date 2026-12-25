package com.zerox00.browser.replay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplaySessionExtraTest {
    private val h = Harness()

    @Test
    fun aTrustedTapIsDispatchedThenAcknowledged() {
        h.session.play(sampleMacro(trusted = true))
        h.say("tap") { put("i", 0).put("x", 10.5).put("y", 20.0).put("vw", 400.0) }
        assertEquals(Triple(10.5f, 20f, 400.0), h.page.taps.single())
        assertEquals("ack", h.page.sent.last().getString("cmd"))
        assertTrue(h.page.plays().single().getJSONObject("opts").getBoolean("trusted"))
    }

    @Test
    fun aTapRequestFromAnUntrustedMacroFails() {
        h.session.play(sampleMacro())
        h.say("tap") { put("i", 0).put("x", 1.0).put("y", 1.0).put("vw", 400.0) }
        assertEquals("tapfail", h.events.ui.failWhy)
        assertTrue(h.page.taps.isEmpty())
    }

    @Test
    fun aPageThatNeverAnswersFailsAfterTheTimeout() {
        h.session.play(sampleMacro())
        h.expireLast()
        assertEquals(ReplayMode.FAILED, h.events.ui.mode)
        assertEquals("noresponse", h.events.ui.failWhy)
    }

    @Test
    fun theTimeoutDoesNothingOnceThePageAnswered() {
        h.session.play(sampleMacro())
        h.say("prog") { put("i", 0).put("n", 1) }
        h.expireLast()
        assertEquals(ReplayMode.PLAYING, h.events.ui.mode)
    }

    @Test
    fun stopSendsStopAndReturnsToIdle() {
        h.session.play(sampleMacro())
        h.session.stop()
        assertEquals("stop", h.page.sent.last().getString("cmd"))
        assertEquals(ReplayMode.IDLE, h.events.ui.mode)
        assertEquals(0, h.events.ui.total)
    }

    @Test
    fun aSecondPlayWhileBusyIsIgnored() {
        h.session.play(sampleMacro())
        h.session.play(sampleMacro(name = "two"))
        assertEquals(1, h.page.plays().size)
    }

    @Test
    fun abortStopsBothRecordingAndPlaying() {
        h.session.play(sampleMacro())
        h.session.abort()
        assertTrue("stopRec" in h.page.commands())
        assertEquals(false, h.session.busy)
    }

    @Test
    fun garbageMessagesAreIgnored() {
        h.session.onMessage("not json")
        h.say("prog") { put("i", 4) }
        assertEquals(ReplayMode.IDLE, h.events.ui.mode)
    }
}
