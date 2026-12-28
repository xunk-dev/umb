package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteFamilyTest {
    @Test
    fun baseOfKeepsRegistrableDomain() {
        assertEquals("instagram.com", SiteFamily.baseOf("www.instagram.com"))
        assertEquals("telegram.org", SiteFamily.baseOf("web.telegram.org"))
        assertEquals("example.co.uk", SiteFamily.baseOf("chat.example.co.uk"))
        assertEquals("localhost", SiteFamily.baseOf("localhost"))
        assertEquals("192.168.1.5", SiteFamily.baseOf("192.168.1.5"))
    }

    @Test
    fun sharedHostingDomainsAreScopedToOneOwner() {
        assertEquals("alice.github.io", SiteFamily.baseOf("alice.github.io"))
        assertEquals("alice.github.io", SiteFamily.baseOf("www.alice.github.io"))
        assertEquals("app.vercel.app", SiteFamily.baseOf("a.b.app.vercel.app"))
        assertEquals("github.io", SiteFamily.baseOf("github.io"))
        val bases = SiteFamily.bases("alice.github.io", "custom1")
        assertTrue(SiteFamily.allows(bases, "chat.alice.github.io"))
        assertFalse(SiteFamily.allows(bases, "bob.github.io"))
        assertFalse(SiteFamily.allows(bases, "github.io"))
    }

    @Test
    fun hostOfHandlesBadInput() {
        assertEquals("www.x.com", SiteFamily.hostOf("https://WWW.x.com/messages"))
        assertEquals("", SiteFamily.hostOf("not a url"))
    }

    @Test
    fun allowsOwnAndRelatedDomainsOnly() {
        val bases = SiteFamily.bases("www.messenger.com", "messenger")
        assertTrue(SiteFamily.allows(bases, "www.messenger.com"))
        assertTrue(SiteFamily.allows(bases, "m.facebook.com"))
        assertFalse(SiteFamily.allows(bases, "evilmessenger.com"))
        assertFalse(SiteFamily.allows(bases, "example.org"))
    }

    @Test
    fun onlyHttpsPagesOfTheSiteAreTrusted() {
        val bases = setOf("instagram.com")
        assertEquals(true, SiteFamily.trusts(bases, "https://www.instagram.com/direct/?a=|b"))
        assertEquals(false, SiteFamily.trusts(bases, "http://instagram.com/"))
        assertEquals(false, SiteFamily.trusts(bases, "https://evil.example/instagram.com"))
        assertEquals(false, SiteFamily.trusts(bases, "https://instagram.com@evil.example/"))
        assertEquals(false, SiteFamily.trusts(bases, "https://evil.example\\@instagram.com/"))
        assertEquals(false, SiteFamily.trusts(bases, null))
    }
}
