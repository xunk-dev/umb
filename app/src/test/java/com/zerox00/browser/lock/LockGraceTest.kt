package com.zerox00.browser.lock

import org.junit.Assert.assertEquals
import org.junit.Test

class LockGraceTest {
    @Test
    fun waitingForACodeNeverShortensTheChosenDelay() {
        assertEquals(180_000L, LockOps.delayFor(0L, true))
        assertEquals(900_000L, LockOps.delayFor(900_000L, true))
        assertEquals(0L, LockOps.delayFor(0L, false))
    }
}
