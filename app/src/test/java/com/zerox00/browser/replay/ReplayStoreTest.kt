package com.zerox00.browser.replay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayStoreTest {
    private var tick = 1000L
    private val prefs = FakePrefs()
    private val store = ReplayStore(prefs) { tick++ }
    private val net = listOf(NetEntry("GET", "https://a.com/x", 200, 5))

    @Test
    fun savingAssignsAnIdAndACreatedTime() {
        val saved = store.save(sampleMacro(net = net))
        assertTrue(saved.id.startsWith("r_"))
        assertEquals(1000L, saved.created)
        assertEquals(1, store.find(saved.id)!!.steps.size)
    }

    @Test
    fun theListLeavesTheNetLogOutAndFindBringsItBack() {
        val saved = store.save(sampleMacro(net = net))
        assertTrue(store.list("a.com").single().net.isEmpty())
        assertEquals(net, store.find(saved.id)!!.net)
    }

    @Test
    fun savingAnExistingIdUpdatesInPlaceAndKeepsTheCreatedTime() {
        val first = store.save(sampleMacro())
        val again = store.save(first.copy(name = "renamed"))
        assertEquals(first.id, again.id)
        assertEquals(first.created, again.created)
        assertEquals(listOf("renamed"), store.list("a.com").map { it.name })
    }

    @Test
    fun listsAreSeparatedByHostAndOrderedByCreation() {
        store.save(sampleMacro(name = "first"))
        store.save(sampleMacro(host = "b.com", name = "other"))
        store.save(sampleMacro(name = "second"))
        assertEquals(listOf("first", "second"), store.list("a.com").map { it.name })
        assertEquals(listOf("other"), store.list("b.com").map { it.name })
    }

    @Test
    fun thirtyOneMacrosKeepTheNewestThirty() {
        val first = store.save(sampleMacro(name = "m0"))
        repeat(ReplayStore.MAX_PER_HOST) { store.save(sampleMacro(name = "m${it + 1}")) }
        val names = store.list("a.com").map { it.name }
        assertEquals(ReplayStore.MAX_PER_HOST, names.size)
        assertFalse("m0" in names)
        assertNull(store.find(first.id))
        assertEquals("m30", names.last())
    }

    @Test
    fun deletingRemovesTheMacroItsNetLogAndItsSchedule() {
        val saved = store.save(sampleMacro(net = net))
        store.setSchedule(ReplaySchedule(saved.id, 9, 30, true), saved.id)
        store.delete(saved.id)
        assertNull(store.find(saved.id))
        assertNull(store.schedule(saved.id))
        assertTrue(prefs.map.keys.none { it.endsWith(saved.id) })
    }

    @Test
    fun everyChangeBumpsTheRevision() {
        val start = store.revision()
        val saved = store.save(sampleMacro())
        val afterSave = store.revision()
        store.delete(saved.id)
        assertTrue(afterSave > start)
        assertTrue(store.revision() > afterSave)
    }

    @Test
    fun exportedMacrosImportBackWithFreshIds() {
        val saved = store.save(sampleMacro(net = net))
        val text = store.export("a.com")
        val other = ReplayStore(FakePrefs()) { tick++ }
        assertEquals(ImportResult(1, 0), other.import(text, "a.com"))
        val copy = other.list("a.com").single()
        assertNotEquals(saved.id, copy.id)
        assertEquals(net, other.find(copy.id)!!.net)
    }

    @Test
    fun importSkipsMacrosOfOtherHosts() {
        store.save(sampleMacro(host = "b.com"))
        store.save(sampleMacro(host = "a.com"))
        val text = ReplayJson.encode(listOf(sampleMacro(host = "a.com"), sampleMacro(host = "b.com"), sampleMacro(host = "c.com")))
        val result = store.import(text, "a.com")
        assertEquals(ImportResult(1, 2), result)
        assertEquals(2, store.list("a.com").size)
        assertEquals(1, store.list("b.com").size)
        assertTrue(store.list("c.com").isEmpty())
    }

    @Test
    fun importingGarbageChangesNothing() {
        store.save(sampleMacro())
        assertEquals(ImportResult(0, 0), store.import("not a replay file", "a.com"))
        assertEquals(1, store.list("a.com").size)
    }

    @Test
    fun aCorruptStoredMacroIsIgnoredNotFatal() {
        val saved = store.save(sampleMacro())
        prefs.map["m_broken"] = "{oops"
        assertEquals(listOf(saved.id), store.list("a.com").map { it.id })
        assertNull(store.find("broken"))
    }

    @Test
    fun aScheduleRoundTripsAndABadOneReadsAsNone() {
        val saved = store.save(sampleMacro())
        store.setSchedule(ReplaySchedule(saved.id, 7, 5, true), saved.id)
        assertEquals(ReplaySchedule(saved.id, 7, 5, true), store.schedule(saved.id))
        prefs.map["s_${saved.id}"] = "99:99:1"
        assertNull(store.schedule(saved.id))
        store.setSchedule(null, saved.id)
        assertNull(store.schedule(saved.id))
        assertNotNull(store.find(saved.id))
    }
}
