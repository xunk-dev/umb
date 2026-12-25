package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LoadRetryTest {
    @Test
    fun backsOffThenGivesUp() {
        val retry = LoadRetry(listOf(100L, 200L))
        assertEquals(100L, retry.next())
        assertEquals(200L, retry.next())
        assertNull(retry.next())
    }

    @Test
    fun resetStartsOver() {
        val retry = LoadRetry(listOf(100L))
        retry.next()
        retry.reset()
        assertEquals(100L, retry.next())
    }
}
