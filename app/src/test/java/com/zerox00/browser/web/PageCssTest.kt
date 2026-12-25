package com.zerox00.browser.web

import com.zerox00.browser.sites.BlockRules
import com.zerox00.browser.sites.Site
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageCssTest {
    private fun site(key: String, block: BlockRules) = Site("id", key, "n", "https://example.com", 0, block = block)

    @Test
    fun feedSelectorsComeFromTheSiteKeyOnly() {
        val rules = BlockRules(feed = true)
        assertTrue(PageCss.selectors(rules, "x").contains("[data-testid=\"sidebarColumn\"]"))
        assertTrue(PageCss.selectors(rules, "instagram").isEmpty())
        assertTrue(PageCss.selectors(rules, "telegram").isEmpty())
        assertTrue(PageCss.selectors(rules, "").isEmpty())
        assertTrue(PageCss.selectors(BlockRules(), "x").isEmpty())
    }

    @Test
    fun customSelectorsAreSplitAndUnsafeOnesDropped() {
        assertEquals(listOf(".a", "div > p"), PageCss.splitCustom(" .a , div > p ,"))
        assertEquals(listOf(":is(a,b)"), PageCss.splitCustom(":is(a,b)"))
        assertTrue(PageCss.splitCustom("@import url(x)").isEmpty())
        assertTrue(PageCss.splitCustom("/* x */ .b").isEmpty())
        assertEquals(listOf(".ok"), PageCss.splitCustom("@media, /*x, .ok"))
    }

    @Test
    fun cssHidesEachSelectorSeparately() {
        val css = PageCss.css(BlockRules(hideCss = ".a, .b"), "")
        assertEquals(".a{display:none!important}.b{display:none!important}", css)
    }

    @Test
    fun scriptIsEmptyWithoutRulesAndEscapedWithThem() {
        assertEquals("", PageCss.script(site("", BlockRules())))
        val script = PageCss.script(site("", BlockRules(hideCss = "a[title=\"x\"]")))
        assertTrue(script.contains("\\\"x\\\""))
        assertFalse(script.contains("__CSS__"))
    }

    @Test
    fun jsStringEscapesQuotesBackslashesAndAngleBrackets() {
        assertEquals("\"a\\\"b\\\\c\"", PageCss.jsString("a\"b\\c"))
        assertEquals("\"\\u003c/style\"", PageCss.jsString("</style"))
        assertEquals("\"a\\nb\"", PageCss.jsString("a\nb"))
    }
}
