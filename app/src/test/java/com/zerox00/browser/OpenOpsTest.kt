package com.zerox00.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenOpsTest {
    private val whatsapp = OpenEntry("wa", 0, "WhatsApp", "Account 1")
    private val work = OpenEntry("wa", 1, "WhatsApp", "Account 2")
    private val telegram = OpenEntry("tg", 0, "Telegram", "Account 1")
    private val all = listOf(whatsapp, work, telegram)

    @Test
    fun keyJoinsTheSiteAndTheSlot() {
        assertEquals("wa#1", work.key)
    }

    @Test
    fun blankQueryKeepsEverything() {
        assertEquals(all, OpenOps.filter(all, ""))
        assertEquals(all, OpenOps.filter(all, "   "))
    }

    @Test
    fun queryMatchesTheSiteNameIgnoringCase() {
        assertEquals(listOf(telegram), OpenOps.filter(all, "  TELE "))
        assertEquals(listOf(whatsapp, work), OpenOps.filter(all, "whats"))
    }

    @Test
    fun queryAlsoMatchesTheAccountName() {
        assertEquals(listOf(work), OpenOps.filter(all, "account 2"))
    }

    @Test
    fun queryWithNoMatchGivesNothing() {
        assertTrue(OpenOps.filter(all, "zzz").isEmpty())
    }

    @Test
    fun pinnedComeFirstAndKeepTheirOrder() {
        val ordered = OpenOps.ordered(all, setOf("tg#0", "wa#1"))
        assertEquals(listOf(work, telegram, whatsapp), ordered)
    }

    @Test
    fun noPinsKeepsTheOrder() {
        assertEquals(all, OpenOps.ordered(all, emptySet()))
    }

    @Test
    fun unpinnedLeavesThePinnedOnes() {
        assertEquals(listOf(whatsapp, telegram), OpenOps.unpinned(all, setOf("wa#1")))
        assertTrue(OpenOps.unpinned(all, all.map { it.key }.toSet()).isEmpty())
    }

    @Test
    fun toggleAddsThenRemoves() {
        val once = OpenOps.toggle(emptySet(), "wa#0")
        assertEquals(setOf("wa#0"), once)
        assertEquals(emptySet<String>(), OpenOps.toggle(once, "wa#0"))
    }

    @Test
    fun encodeAndDecodeRoundTrip() {
        val keys = setOf("wa#0", "tg#2", "x#1")
        assertEquals(keys, OpenOps.decode(OpenOps.encode(keys)))
        assertEquals(emptySet<String>(), OpenOps.decode(""))
    }

    @Test
    fun accountsOfOneSiteShareAGroup() {
        val entries = listOf(OpenEntry("wa", 1, "WA", "2"), OpenEntry("tg", 0, "TG", "1"), OpenEntry("wa", 0, "WA", "1"))
        val groups = OpenOps.groups(entries, setOf("tg#0"))
        assertEquals(listOf(listOf("tg#0"), listOf("wa#0", "wa#1")), groups.map { group -> group.map { it.key } })
    }
}
