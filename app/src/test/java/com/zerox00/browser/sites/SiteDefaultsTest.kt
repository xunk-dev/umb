package com.zerox00.browser.sites

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteDefaultsTest {
    @Test
    fun keysAreUnique() {
        val keys = SiteDefaults.all().map { it.key }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun selfCheckIsListedAndItsPageExists() {
        val site = SiteDefaults.all().firstOrNull { it.key == "check" }
        assertTrue(site != null)
        assertEquals(SITE_CHECK_URL, site!!.url)
        val page = File("src/main/assets/test/self.html")
        assertTrue(page.exists())
    }

    @Test
    fun newSitesAreListedWithHttpsUrls() {
        val sites = SiteDefaults.all().associateBy { it.key }
        listOf("snapchat", "tiktok", "reddit", "slack", "linkedin").forEach { key ->
            assertTrue(key, sites[key]?.url?.startsWith("https://") == true)
        }
    }
}
