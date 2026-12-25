package com.zerox00.browser.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdapterUpdateTest {
    @Test
    fun onlyAHigherVersionReplacesTheCurrentOne() {
        assertTrue(AdapterSource.newer(2, 1))
        assertFalse(AdapterSource.newer(1, 1))
        assertFalse(AdapterSource.newer(0, 1))
    }

    @Test
    fun onlyHttpsIsFetched() {
        assertTrue(AdapterUpdater.allowed("https://example.com/a.json"))
        assertFalse(AdapterUpdater.allowed("http://example.com/a.json"))
        assertFalse(AdapterUpdater.allowed(""))
    }
}
