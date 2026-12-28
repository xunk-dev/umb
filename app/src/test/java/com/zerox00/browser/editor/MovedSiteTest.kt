package com.zerox00.browser.editor

import com.zerox00.browser.sites.SiteDefaults
import org.junit.Assert.assertEquals
import org.junit.Test

class MovedSiteTest {
    private val instagram = SiteDefaults.all().first { it.id == "instagram" }
    private val draft = SiteDraft.from(instagram, "unused", "Instagram")

    @Test
    fun aBuiltInSiteKeepsItsKeyOnItsOwnDomain() {
        assertEquals("instagram", draft.copy(url = "https://instagram.com/").toSite("Instagram").key)
    }

    @Test
    fun aBuiltInSiteMovedElsewhereGetsItsOwnKeyAndKeepsItsName() {
        val moved = draft.copy(url = "https://example.com/").toSite("Instagram")
        assertEquals("moved_instagram", moved.key)
        assertEquals("Instagram", moved.name)
    }

    @Test
    fun anAddedSiteGetsItsOwnKeyAndKeepsItsName() {
        val blank = SiteDraft.from(null, "u1", "")
        val added = blank.copy(name = "mine", url = "https://example.com").toSite("")
        assertEquals("u1", added.key)
        val saved = SiteDraft.from(added, "u2", "mine").toSite("mine")
        assertEquals("u1", saved.key)
        assertEquals("mine", saved.name)
    }
}
