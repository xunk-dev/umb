package com.zerox00.browser.replay

import com.zerox00.browser.R
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayLoopTest {
    private val h = Harness()

    private fun looped(max: Int = 3, left: Int = 600_000): Macro {
        val base = requestsMacro(rawReq("GET", "/api/next"), rawReq("POST", "/api/rate"))
        val spec = JSONObject().put("from", 0).put("to", 1).put("max", max).put("gap", 800).put("left", left)
        return ReplayDynOps.setLoop(base, spec)
    }

    private fun lastPlay(): JSONObject = h.page.sent.last { it.optString("cmd") == "playReq" }

    @Test
    fun theIterationCountIsCappedAndDefaulted() {
        val big = ReplayDyn.loop(JSONObject().put("from", 0).put("to", 1).put("max", 5000), 2)!!
        assertEquals(ReplayDyn.MAX_ITER, big.getInt("max"))
        val plain = ReplayDyn.loop(JSONObject().put("from", 0).put("to", 1), 2)!!
        assertEquals(ReplayDyn.DEFAULT_ITER, plain.getInt("max"))
        assertEquals(ReplayDyn.DEFAULT_GAP, plain.getInt("gap"))
    }

    @Test
    fun theGapAndTotalTimeCannotBeLoweredOrRaisedPastTheirLimits() {
        val spec = JSONObject().put("from", 0).put("to", 1).put("gap", 5).put("left", 99_999_999)
        val clean = ReplayDyn.loop(spec, 2)!!
        assertEquals(ReplayDyn.MIN_GAP, clean.getInt("gap"))
        assertEquals(ReplayDyn.MAX_LEFT, clean.getInt("left"))
    }

    @Test
    fun aRangeOutsideTheMacroIsClampedAndAnEmptyOneIsDropped() {
        val clamped = ReplayDyn.loop(JSONObject().put("from", 0).put("to", 99), 2)!!
        assertEquals(1, clamped.getInt("to"))
        assertNull(ReplayDyn.loop(JSONObject().put("from", 1).put("to", 0), 2))
        assertNull(ReplayDyn.loop(JSONObject().put("from", 0).put("to", 0), 0))
    }

    @Test
    fun aStopConditionNeedsItsTarget() {
        assertNull(ReplayDyn.stop(JSONObject().put("k", "miss")))
        assertNull(ReplayDyn.stop(JSONObject().put("k", "eval").put("sel", "a")))
        val ok = ReplayDyn.stop(JSONObject().put("k", "text").put("sel", ".end").put("text", "none left"))!!
        assertEquals("none left", ok.getString("text"))
    }

    @Test
    fun anImportedLoopStartsOffAndStaysOutOfThePlan() {
        val text = ReplayJson.encode(listOf(looped()), true)
        val back = ReplayJson.decode(text, setOf("a.com"))!!.single()
        assertFalse(back.loop!!.getBoolean("on"))
        assertEquals(0, ReplayDyn.estimate(back))
    }

    @Test
    fun aStoredLoopRoundTripsWithItsStopCondition() {
        val stop = JSONObject().put("k", "miss").put("sel", ".card")
        val src = looped().let { it.copy(loop = JSONObject(it.loop.toString()).put("stop", stop)) }
        val back = ReplayJson.decode(ReplayJson.encode(listOf(src), true))!!.single()
        assertEquals(3, back.loop!!.getInt("max"))
        assertEquals(".card", back.loop!!.getJSONObject("stop").getString("sel"))
        assertTrue(back.loop!!.getBoolean("on"))
    }

    @Test
    fun theFirstPlayCarriesTheLoopAndIterationZero() {
        h.session.play(looped())
        val cmd = lastPlay()
        assertEquals(3, cmd.getJSONObject("loops").getInt("max"))
        assertEquals(0, cmd.getInt("iter"))
        assertEquals(3, h.events.ui.iterMax)
    }

    @Test
    fun theIterationCounterSurvivesAPageLoadInTheMiddleOfTheBody() {
        h.session.play(looped())
        h.say("reqProg") { put("i", 0) }
        h.say("loopProg") { put("i", 0).put("k", 1).put("n", 3) }
        h.say("hello") { put("url", "https://a.com/") }
        val cmd = lastPlay()
        assertEquals(1, cmd.getInt("iter"))
        assertEquals(0, cmd.getInt("from"))
        assertEquals(1, h.events.ui.iter)
    }

    @Test
    fun aStateChangingStepInFlightIsAssumedSentSoTheNextIterationStarts() {
        h.session.play(looped())
        h.say("loopProg") { put("i", 1).put("k", 1).put("n", 3) }
        h.say("reqProg") { put("i", 1) }
        h.say("hello") { put("url", "https://a.com/") }
        val cmd = lastPlay()
        assertEquals(2, cmd.getInt("iter"))
        assertEquals(0, cmd.getInt("from"))
    }

    @Test
    fun aPageLoadAtTheEndOfTheBodyStartsTheNextIteration() {
        h.session.play(looped())
        h.say("reqDid") { put("i", 1).put("s", 200) }
        h.say("hello") { put("url", "https://a.com/") }
        val cmd = lastPlay()
        assertEquals(1, cmd.getInt("iter"))
        assertEquals(0, cmd.getInt("from"))
    }

    @Test
    fun theLastIterationEndsTheRunAfterAPageLoad() {
        h.session.play(looped(max = 2))
        h.say("loopProg") { put("i", 1).put("k", 1).put("n", 2) }
        h.say("reqDid") { put("i", 1).put("s", 200) }
        h.say("hello") { put("url", "https://a.com/") }
        assertEquals(ReplayMode.DONE, h.events.ui.mode)
    }

    @Test
    fun theTotalTimeCapStopsTheRunOnTheNextLoad() {
        h.session.play(looped(left = 10_000))
        h.say("reqDid") { put("i", 1).put("s", 200) }
        h.now = 11_000
        h.say("hello") { put("url", "https://a.com/") }
        assertEquals(ReplayMode.FAILED, h.events.ui.mode)
        assertEquals("timecap", h.events.ui.failWhy)
    }

    @Test
    fun theTimeLeftShrinksOnEveryResend() {
        h.session.play(looped(left = 60_000))
        h.now = 20_000
        h.say("reqDid") { put("i", 0).put("s", 200) }
        h.say("hello") { put("url", "https://a.com/") }
        assertEquals(40_000, lastPlay().getJSONObject("loops").getInt("left"))
    }

    @Test
    fun sentRequestsAreCountedAndPassedBack() {
        h.session.play(looped())
        h.say("reqDid") { put("i", 0).put("s", 200) }
        h.say("reqDid") { put("i", 1).put("s", 200) }
        h.say("hello") { put("url", "https://a.com/") }
        assertEquals(2, lastPlay().getInt("sent"))
    }

    @Test
    fun aWaitFailureStopsWithItsReason() {
        h.session.play(looped())
        h.say("waitFail") { put("i", 0).put("why", "wait_visible") }
        assertEquals(ReplayMode.FAILED, h.events.ui.mode)
        assertEquals("wait_visible", h.events.ui.failWhy)
        assertEquals(R.string.replay_why_wait_visible, dynWhyRes("wait_visible"))
    }

    @Test
    fun stopAlwaysWorksAndClearsTheCounter() {
        h.session.play(looped())
        h.say("loopProg") { put("i", 0).put("k", 2).put("n", 3) }
        assertEquals(2, h.events.ui.iter)
        h.session.stop()
        assertEquals("stop", h.page.sent.last().getString("cmd"))
        assertEquals(0, h.events.ui.iter)
        assertEquals(ReplayMode.IDLE, h.events.ui.mode)
    }

    @Test
    fun theRunEstimateCountsTheLoopBody() {
        assertEquals(400, ReplayDyn.estimate(looped(max = 200)))
        assertEquals(2, ReplayDyn.estimate(looped().copy(loop = null)))
    }
}
