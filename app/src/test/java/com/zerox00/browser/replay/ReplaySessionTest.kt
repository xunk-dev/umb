package com.zerox00.browser.replay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplaySessionTest {
    private val h = Harness()
    private val macro = sampleMacro(steps = listOf(clickStep("a"), inputStep("b", "hi"), clickStep("c")))

    private fun lastFrom(): Int = h.page.plays().last().getInt("from")

    private fun prog(i: Int) = h.say("prog") { put("i", i).put("n", 3) }

    @Test
    fun playOnTheStartDocumentSendsAllStepsFromZero() {
        h.session.play(macro)
        val play = h.page.plays().single()
        assertEquals(3, play.getJSONArray("steps").length())
        assertEquals(0, play.getInt("from"))
        assertFalse(play.getJSONObject("opts").getBoolean("trusted"))
        assertEquals(ReplayMode.PLAYING, h.events.ui.mode)
    }

    @Test
    fun playElsewhereLoadsTheStartUrlAndWaitsForHello() {
        h.page.current = "https://a.com/other"
        h.session.play(macro)
        assertEquals(listOf("https://a.com/"), h.page.loads)
        assertTrue(h.page.plays().isEmpty())
        h.say("hello") { put("url", "https://a.com/") }
        assertEquals(0, lastFrom())
    }

    @Test
    fun progressMessagesMoveTheIndex() {
        h.session.play(macro)
        prog(1)
        assertEquals(1, h.events.ui.index)
        h.say("did") { put("i", 1) }
        assertEquals(2, h.events.ui.index)
        assertEquals(3, h.events.ui.total)
    }

    @Test
    fun aHelloInsideAClickAssumesTheClickRan() {
        h.session.play(macro)
        prog(0)
        h.say("hello") { put("url", "https://a.com/two") }
        assertEquals(2, h.page.plays().size)
        assertEquals(1, lastFrom())
    }

    @Test
    fun aHelloInsideAnInputRedoesTheInput() {
        h.session.play(macro)
        prog(1)
        h.say("hello") { put("url", "https://a.com/two") }
        assertEquals(1, lastFrom())
    }

    @Test
    fun aNavStepLoadsTheUrlAndContinuesAfterTheNextHello() {
        val navMacro = sampleMacro(steps = listOf(navStep("https://a.com/x"), clickStep("c")))
        h.session.play(navMacro)
        prog(0)
        h.say("nav") { put("url", "https://a.com/x").put("i", 0) }
        assertEquals("https://a.com/x", h.page.loads.last())
        h.say("hello") { put("url", "https://a.com/x") }
        assertEquals(1, lastFrom())
    }

    @Test
    fun aNavToAForeignHostOrScriptIsRefused() {
        h.session.play(macro)
        h.say("nav") { put("url", "https://evil.com/").put("i", 0) }
        assertEquals(ReplayMode.FAILED, h.events.ui.mode)
        assertEquals("refused", h.events.ui.failWhy)
        assertTrue(h.page.loads.isEmpty())
        h.session.stop()
        h.session.play(macro)
        h.say("nav") { put("url", "javascript:alert(1)").put("i", 0) }
        assertEquals("refused", h.events.ui.failWhy)
    }

    @Test
    fun aConfirmedForeignHostIsAllowed() {
        h.session.play(macro, setOf("evil.com"))
        h.say("nav") { put("url", "https://www.evil.com/p").put("i", 0) }
        assertEquals("https://www.evil.com/p", h.page.loads.last())
        assertEquals(ReplayMode.PLAYING, h.events.ui.mode)
    }

    @Test
    fun aForeignStartUrlIsRefusedWithoutLoading() {
        h.session.play(macro.copy(startUrl = "https://other.com/"))
        assertEquals("refused", h.events.ui.failWhy)
        assertTrue(h.page.loads.isEmpty())
    }

    @Test
    fun pauseThenAReloadMarksTheSessionStaleAndResumeReplays() {
        h.session.play(macro)
        prog(0)
        h.session.pause()
        assertEquals(ReplayMode.PAUSED, h.events.ui.mode)
        h.say("hello") { put("url", "https://a.com/two") }
        assertEquals(1, h.page.plays().size)
        h.session.resume()
        assertEquals(2, h.page.plays().size)
        assertEquals(1, lastFrom())
        assertEquals(ReplayMode.PLAYING, h.events.ui.mode)
    }

    @Test
    fun pauseWithoutAReloadResumesWithAResumeCommand() {
        h.session.play(macro)
        prog(0)
        h.session.pause()
        h.session.resume()
        assertEquals("resume", h.page.sent.last().getString("cmd"))
        assertEquals(1, h.page.plays().size)
    }

    @Test
    fun aFailureStopsAndResumeRetriesTheSameStep() {
        h.session.play(macro)
        h.say("fail") { put("i", 1).put("why", "missing").put("type", "input").put("sel", "#b") }
        assertEquals(ReplayMode.FAILED, h.events.ui.mode)
        assertEquals(1, h.events.ui.failIndex)
        assertEquals("missing", h.events.ui.failWhy)
        h.session.resume()
        assertEquals(1, lastFrom())
        assertEquals(-1, h.events.ui.failIndex)
    }

    @Test
    fun aManualStepPausesUntilResume() {
        h.session.play(macro)
        h.say("manual") { put("i", 1) }
        assertEquals(ReplayMode.PAUSED, h.events.ui.mode)
        assertTrue(h.events.ui.manual)
        h.session.resume()
        assertEquals("resume", h.page.sent.last().getString("cmd"))
        assertFalse(h.events.ui.manual)
    }

    @Test
    fun aManualStepAfterAReloadContinuesAtTheNextStep() {
        h.session.play(macro)
        h.say("manual") { put("i", 1) }
        h.say("hello") { put("url", "https://a.com/two") }
        h.session.resume()
        assertEquals(2, lastFrom())
    }

    @Test
    fun finishingEveryStepEndsInDone() {
        h.session.play(macro)
        h.say("done") { put("n", 3) }
        assertEquals(ReplayMode.DONE, h.events.ui.mode)
        assertEquals(3, h.events.ui.index)
        assertFalse(h.session.busy)
    }

    @Test
    fun aHelloAfterTheLastClickFinishesWithoutPlaying() {
        val single = sampleMacro(steps = listOf(clickStep("a")))
        h.session.play(single)
        prog(0)
        h.say("hello") { put("url", "https://a.com/two") }
        assertEquals(ReplayMode.DONE, h.events.ui.mode)
        assertEquals(1, h.page.plays().size)
    }
}
