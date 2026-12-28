package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PullMathTest {
    @Test
    fun onlyASteepDownwardDragCounts() {
        assertEquals(0f, PullMath.progress(0f, -50f, 100f), 0f)
        assertEquals(0f, PullMath.progress(100f, 80f, 100f), 0f)
        assertTrue(PullMath.progress(0f, 200f, 100f) >= PullMath.ARMED)
    }
}
