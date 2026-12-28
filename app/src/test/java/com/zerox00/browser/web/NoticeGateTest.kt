package com.zerox00.browser.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeGateTest {
    private var clock = 10_000L
    private val gate = NoticeGate({ clock })

    private fun notice(body: String) = PageNotice("Chat", body)

    @Test
    fun firstNoticeIsAccepted() {
        assertTrue(gate.accept(notice("hi")))
    }

    @Test
    fun burstWithinTheMinimumGapIsDropped() {
        assertTrue(gate.accept(notice("a")))
        clock += 500
        assertFalse(gate.accept(notice("b")))
        clock += 2_000
        assertTrue(gate.accept(notice("c")))
    }

    @Test
    fun sameTextIsDroppedUntilTheRepeatWindowPasses() {
        assertTrue(gate.accept(notice("same")))
        clock += 5_000
        assertFalse(gate.accept(notice("same")))
        clock += 30_000
        assertTrue(gate.accept(notice("same")))
    }

    @Test
    fun differentTextIsAcceptedOnceTheGapPasses() {
        assertTrue(gate.accept(notice("one")))
        clock += 3_000
        assertTrue(gate.accept(notice("two")))
    }
}
