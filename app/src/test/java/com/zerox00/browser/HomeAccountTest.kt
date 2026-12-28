package com.zerox00.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeAccountTest {
    @Test
    fun closedSiteShowsItsChosenSlotAsClosed() {
        assertEquals(AccountLabel(1, false), AccountLabel.of(1, emptyList()))
    }

    @Test
    fun openSiteKeepsTheChosenSlotWhenItIsOpen() {
        val label = AccountLabel.of(2, listOf(0, 2))
        assertEquals(2, label.slot)
        assertTrue(label.open)
    }

    @Test
    fun openSiteFallsBackToAnOpenSlotWhenTheChosenOneIsNot() {
        val label = AccountLabel.of(1, listOf(2))
        assertEquals(2, label.slot)
        assertTrue(label.open)
        assertFalse(AccountLabel.of(1, emptyList()).open)
    }
}
