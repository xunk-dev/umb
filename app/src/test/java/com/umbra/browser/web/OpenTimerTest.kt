package com.umbra.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OpenTimerTest {
    @Test
    fun reportsElapsedOnceAfterStart() {
        var now = 100L
        val timer = OpenTimer { now }
        assertNull(timer.finish())
        timer.start()
        now = 350L
        assertEquals(250L, timer.finish())
        assertNull(timer.finish())
    }
}
