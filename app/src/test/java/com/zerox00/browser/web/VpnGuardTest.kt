package com.zerox00.browser.web

import org.junit.Assert.assertFalse
import org.junit.Test

class VpnGuardTest {
    @Test
    fun aGuardThatWasNeverTurnedOnBlocksNothing() {
        assertFalse(VpnGuard.enabled)
        assertFalse(VpnGuard.blocks())
    }
}
