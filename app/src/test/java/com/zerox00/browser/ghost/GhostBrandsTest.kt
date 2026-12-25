package com.zerox00.browser.ghost

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GhostBrandsTest {
    private fun header(major: Int, full: String = GhostBrands.fullVersion(major)) =
        GhostBrands.list(major, full).joinToString(", ") { "\"${it.brand}\";v=\"${it.major}\"" }

    @Test
    fun claimsChromiumAndChromeAtTheRealMajor() {
        val list = GhostBrands.list(131)
        assertEquals(listOf("131", "131"), list.filter { it.brand == "Chromium" || it.brand == "Google Chrome" }.map { it.major })
        assertTrue(list.any { it.brand == "Google Chrome" && it.full == "131.0.0.0" })
    }

    @Test
    fun neverNamesTheWebView() {
        assertFalse(GhostBrands.list(130).any { it.brand.contains("WebView", true) })
    }

    @Test
    fun matchesTheBrandListChromePublishes() {
        assertEquals("\"Chromium\";v=\"110\", \"Not A(Brand\";v=\"24\", \"Google Chrome\";v=\"110\"", header(110))
        assertEquals("\"Chromium\";v=\"124\", \"Google Chrome\";v=\"124\", \"Not-A.Brand\";v=\"99\"", header(124))
        assertEquals("\"Chromium\";v=\"130\", \"Google Chrome\";v=\"130\", \"Not?A_Brand\";v=\"99\"", header(130))
        assertEquals("\"Google Chrome\";v=\"131\", \"Chromium\";v=\"131\", \"Not_A Brand\";v=\"24\"", header(131))
    }

    @Test
    fun greaseBrandFollowsTheMajor() {
        assertEquals("Not A(Brand", GhostBrands.grease(110).brand)
        assertEquals("24.0.0.0", GhostBrands.grease(110).full)
        assertEquals("99.0.0.0", GhostBrands.grease(124).full)
        assertEquals("8", GhostBrands.grease(129).major)
    }

    @Test
    fun alwaysThreeBrandsWithEachOnce() {
        for (major in 100..160) {
            val brands = GhostBrands.list(major).map { it.brand }
            assertEquals("$major", 3, brands.toSet().size)
            assertTrue("$major", "Chromium" in brands && "Google Chrome" in brands)
        }
    }

    @Test
    fun usesTheRealFullVersionWhenItBelongsToTheMajor() {
        assertEquals("124.0.6367.118", GhostBrands.fullVersion(124, "124.0.6367.118"))
        assertTrue(GhostBrands.list(124, "124.0.6367.118").filter { it.brand != GhostBrands.grease(124).brand }.all { it.full == "124.0.6367.118" })
        assertEquals("124.0.0.0", GhostBrands.fullVersion(124, "123.0.6312.99"))
        assertEquals("124.0.0.0", GhostBrands.fullVersion(124, "1240.1.2.3"))
        assertEquals("124.0.0.0", GhostBrands.fullVersion(124, null))
        assertEquals("124.0.0.0", GhostBrands.fullVersion(124, ""))
    }

    @Test
    fun fullVersionMatchesTheReducedUserAgent() {
        assertEquals("130.0.0.0", GhostBrands.fullVersion(130))
    }
}
