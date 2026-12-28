package com.zerox00.browser.web

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenSitesTest {
    @After
    fun clean() {
        OpenSites.accounts().forEach {
            OpenSites.remove(it.first, it.second)
            OpenSites.forget(it.first, it.second)
        }
        OpenSites.unbind(this)
    }

    @Test
    fun accountsListEveryOpenSlot() {
        OpenSites.add("wa", 0)
        OpenSites.add("wa", 1)
        OpenSites.add("tg", 0)
        assertEquals(listOf("wa" to 0, "wa" to 1, "tg" to 0), OpenSites.accounts())
    }

    @Test
    fun shownIsClearedWhenItsAccountCloses() {
        OpenSites.add("wa", 0)
        OpenSites.show("wa", 0)
        assertEquals("wa" to 0, OpenSites.current())
        OpenSites.remove("wa", 0)
        assertNull(OpenSites.current())
    }

    @Test
    fun closeIsRefusedWithoutAnOwner() {
        assertFalse(OpenSites.close("wa", 0))
    }

    @Test
    fun closeReachesTheBoundOwner() {
        val seen = mutableListOf<Pair<String, Int>>()
        OpenSites.bind(this) { id, slot -> seen += id to slot }
        assertTrue(OpenSites.close("wa", 2))
        assertEquals(listOf("wa" to 2), seen)
    }

    @Test
    fun onlyTheOwnerCanUnbind() {
        OpenSites.bind(this) { _, _ -> }
        OpenSites.unbind(Any())
        assertTrue(OpenSites.close("wa", 0))
        OpenSites.unbind(this)
        assertFalse(OpenSites.close("wa", 0))
    }

    @Test
    fun savedAccountsSurviveUntilClosed() {
        var text = ""
        OpenSites.restore("wa#1") { text = it }
        assertEquals(listOf("wa" to 1), OpenSites.accounts())
        OpenSites.add("tg", 0)
        OpenSites.remove("tg", 0)
        assertEquals("wa#1\ntg#0", text)
        OpenSites.close("wa", 1)
        assertEquals("tg#0", text)
    }

    @Test
    fun accountKeyJoinsIdAndSlot() {
        assertEquals("wa#1", accountKey("wa", 1))
    }
}
