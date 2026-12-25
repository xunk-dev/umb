package com.zerox00.browser.sites

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteListTest {
    private fun site(id: String, name: String = id) = Site(id, "", name, "https://$id.com", 0)

    private fun ids(list: List<Site>) = list.map { it.id }

    @Test
    fun upsertAppendsNewAndReplacesExisting() {
        val base = listOf(site("a"), site("b"))
        assertEquals(listOf("a", "b", "c"), ids(SiteList.upsert(base, site("c"))))
        val replaced = SiteList.upsert(base, site("a", "renamed"))
        assertEquals(listOf("a", "b"), ids(replaced))
        assertEquals("renamed", replaced[0].name)
    }

    @Test
    fun removeDropsOnlyThatId() {
        assertEquals(listOf("a", "c"), ids(SiteList.remove(listOf(site("a"), site("b"), site("c")), "b")))
    }

    @Test
    fun reorderFollowsGivenIdsKeepsUnknownAtEnd() {
        val base = listOf(site("a"), site("b"), site("c"), site("d"))
        assertEquals(listOf("c", "a", "b", "d"), ids(SiteList.reorder(base, listOf("c", "a", "b"))))
        assertEquals(listOf("b", "a", "c", "d"), ids(SiteList.reorder(base, listOf("b", "ghost", "a", "b"))))
        assertEquals(ids(base), ids(SiteList.reorder(base, ids(base))))
    }

    @Test
    fun moveShiftsAndStopsAtEdges() {
        val base = listOf(site("a"), site("b"), site("c"))
        assertEquals(listOf("b", "a", "c"), ids(SiteList.move(base, "b", -1)))
        assertEquals(listOf("a", "c", "b"), ids(SiteList.move(base, "b", 1)))
        assertEquals(base, SiteList.move(base, "a", -1))
        assertEquals(base, SiteList.move(base, "c", 1))
        assertEquals(base, SiteList.move(base, "missing", 1))
    }

    @Test
    fun withMissingAddsOnlyAbsentDefaults() {
        val merged = SiteList.withMissing(listOf(site("a")), listOf(site("a", "x"), site("b")))
        assertEquals(listOf("a", "b"), ids(merged))
        assertEquals("a", merged[0].name)
    }

    @Test
    fun matchesIgnoresCaseAndBlankQuery() {
        assertTrue(SiteList.matches("Instagram", "insta"))
        assertTrue(SiteList.matches("Instagram", "  "))
        assertFalse(SiteList.matches("Instagram", "x1"))
    }

    @Test
    fun newIdSkipsTakenValues() {
        assertEquals("u5", SiteList.newId(5, emptySet()))
        assertEquals("u7", SiteList.newId(5, setOf("u5", "u6")))
    }

    @Test
    fun cleanSelectorsRemovesBlockBreakingCharacters() {
        assertEquals("div.a > p, .b", SiteList.cleanSelectors("div.a > p, .b"))
        assertEquals("a b", SiteList.cleanSelectors("a{} <b;"))
    }

    @Test
    fun normalizeUrlAddsSchemeAndRejectsBadInput() {
        assertEquals("https://instagram.com/direct", SiteList.normalizeUrl(" instagram.com/direct "))
        assertEquals("https://example.org/x", SiteList.normalizeUrl("http://example.org/x"))
        assertEquals(SITE_CHECK_URL, SiteList.normalizeUrl(SITE_CHECK_URL))
        assertNull(SiteList.normalizeUrl(""))
        assertNull(SiteList.normalizeUrl("a b.com"))
        assertNull(SiteList.normalizeUrl("ftp://example.com"))
        assertNull(SiteList.normalizeUrl("https://"))
        assertNull(SiteList.normalizeUrl("nodots"))
        assertNull(SiteList.normalizeUrl("javascript:alert(1)"))
    }
}
