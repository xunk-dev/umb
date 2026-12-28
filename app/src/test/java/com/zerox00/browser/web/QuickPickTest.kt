package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickPickTest {
    private val ids = listOf("a", "b", "c", "d", "e", "f", "g")

    @Test
    fun fewSitesAllFitWithoutTheMoreChip() {
        val pick = QuickPick.of(listOf("a", "b", "c"), "b")
        assertEquals(listOf("a", "b", "c"), pick.visible)
        assertEquals(0, pick.rest)
    }

    @Test
    fun exactlyFiveStillHasNoRest() {
        assertEquals(0, QuickPick.of(ids.take(5), "a").rest)
    }

    @Test
    fun manySitesShowFiveAndCountTheRest() {
        val pick = QuickPick.of(ids, "a")
        assertEquals(listOf("a", "b", "c", "d", "e"), pick.visible)
        assertEquals(2, pick.rest)
    }

    @Test
    fun currentSiteBeyondTheFirstFiveTakesTheLastSlot() {
        val pick = QuickPick.of(ids, "g")
        assertEquals(listOf("a", "b", "c", "d", "g"), pick.visible)
        assertEquals(2, pick.rest)
    }

    @Test
    fun unknownCurrentChangesNothing() {
        assertEquals(listOf("a", "b", "c", "d", "e"), QuickPick.of(ids, "zz").visible)
    }
}
