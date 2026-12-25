package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MicSessionTest {
    private var now = 1000L
    private val limits = MicLimits(playStartMs = 5000, leadMs = 300, tailMs = 250, endMarginMs = 4000)
    private val session = MicSession({ now }, limits)

    private fun signal(text: String) = session.onSignal(MicSignal.parse(text)!!)

    @Test
    fun followsTheHappyPath() {
        signal("open")
        assertEquals(MicState.OPEN, session.state)
        session.expectPlayStart()
        signal("play|2.000")
        assertEquals(MicState.PLAYING, session.state)
        signal("end")
        assertEquals(MicState.ENDED, session.state)
        assertNull(session.msUntilDeadline())
        assertEquals(MicLevel.AUTO, session.level)
    }

    @Test
    fun playStartTimeoutFailsAndLowersLevelOneStep() {
        session.expectPlayStart()
        now += 4999
        assertFalse(session.check())
        now += 1
        assertTrue(session.check())
        assertEquals(MicState.FAILED, session.state)
        assertEquals(MicLevel.SEMI, session.level)
        assertNull(session.msUntilDeadline())
    }

    @Test
    fun endDeadlineUsesDurationLeadTailAndMargin() {
        signal("play|2.000")
        assertEquals(300L + 2000L + 250L + 4000L, session.msUntilDeadline())
        now += 6550
        assertTrue(session.check())
        assertEquals(MicState.FAILED, session.state)
    }

    @Test
    fun levelStopsAtManual() {
        repeat(4) {
            signal("error|x")
        }
        assertEquals(MicLevel.MANUAL, session.level)
    }

    @Test
    fun closingWhilePlayingEndsAndClosingWhenIdleResets() {
        signal("play|1.000")
        signal("close")
        assertEquals(MicState.ENDED, session.state)
        session.reset()
        signal("open")
        signal("close")
        assertEquals(MicState.IDLE, session.state)
    }

    @Test
    fun newAttemptAfterFailureStartsFromIdle() {
        signal("error|data")
        assertEquals(MicState.FAILED, session.state)
        session.expectPlayStart()
        assertEquals(MicState.IDLE, session.state)
    }

    @Test
    fun autoRunWaitsForSendBeforeEnding() {
        session.beginAuto()
        assertEquals(16000L, session.msUntilDeadline())
        signal("open")
        signal("play|2.000")
        assertEquals(MicState.PLAYING, session.state)
        signal("end")
        assertEquals(MicState.PLAYING, session.state)
        assertEquals(10000L, session.msUntilDeadline())
        signal("sent")
        assertEquals(MicState.ENDED, session.state)
        assertNull(session.msUntilDeadline())
        assertEquals(MicLevel.AUTO, session.level)
    }

    @Test
    fun autoRunThatNeverSendsFailsAndLowersLevel() {
        session.beginAuto()
        signal("play|1.000")
        signal("end")
        now += 10001
        assertTrue(session.check())
        assertEquals(MicState.FAILED, session.state)
        assertEquals(MicLevel.SEMI, session.level)
    }

    @Test
    fun missingSelectorFailsAndLowersLevel() {
        session.beginAuto()
        signal("miss|mic")
        assertEquals(MicState.FAILED, session.state)
        assertEquals(MicLevel.SEMI, session.level)
        assertNull(session.msUntilDeadline())
    }

    @Test
    fun endAfterAutoRunIsNotHeldOnTheNextManualRun() {
        session.beginAuto()
        signal("miss|send")
        session.expectPlayStart()
        signal("play|1.000")
        signal("end")
        assertEquals(MicState.ENDED, session.state)
    }

    @Test
    fun demoteLowersLevelWithoutFailing() {
        session.beginAuto()
        session.demote()
        assertEquals(MicState.IDLE, session.state)
        assertEquals(MicLevel.SEMI, session.level)
        assertNull(session.msUntilDeadline())
        session.demote()
        session.demote()
        assertEquals(MicLevel.MANUAL, session.level)
    }

    @Test
    fun armedWaitUsesTheLongerLimit() {
        session.expectPlayStart(limits.armMs)
        assertEquals(15000L, session.msUntilDeadline())
        now += 15001
        assertTrue(session.check())
        assertEquals(MicLevel.SEMI, session.level)
    }

    @Test
    fun anUnconfirmedSendDoesNotLowerTheLevel() {
        session.beginAuto()
        assertTrue(session.busy)
        signal("play|1.000")
        signal("end")
        signal("unsure")
        assertFalse(session.busy)
        assertEquals(MicState.IDLE, session.state)
        assertEquals(MicLevel.AUTO, session.level)
    }

    @Test
    fun returningToThePageTriesAutoAgain() {
        val session = MicSession({ 0L })
        session.demote()
        session.retryAuto()
        assertEquals(MicLevel.AUTO, session.level)
    }

    @Test
    fun nonFinitePlayLengthFallsBackToTheMargins() {
        signal("play|NaN")
        assertEquals(MicState.PLAYING, session.state)
        assertEquals(300L + 250L + 4000L, session.msUntilDeadline())
        signal("play|Infinity")
        assertEquals(300L + 250L + 4000L, session.msUntilDeadline())
        signal("play|-5")
        assertEquals(300L + 250L + 4000L, session.msUntilDeadline())
    }
}
