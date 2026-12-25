package com.zerox00.browser.replay

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayOpsTest {
    private val macro = sampleMacro(steps = listOf(clickStep("a", 5), clickStep("b", 6), clickStep("c", 7)))

    @Test
    fun deletingAStepRemovesOnlyThatStep() {
        val out = ReplayOps.deleteStep(macro, 1)
        assertEquals(listOf(5, 7), out.steps.map { it.delay })
        assertEquals(3, macro.steps.size)
    }

    @Test
    fun deletingOutsideTheRangeChangesNothing() {
        assertEquals(macro, ReplayOps.deleteStep(macro, 3))
        assertEquals(macro, ReplayOps.deleteStep(macro, -1))
    }

    @Test
    fun theDelayIsClampedAndTheOriginalStepIsUntouched() {
        val out = ReplayOps.setDelay(macro, 0, 9_999_999)
        assertEquals(ReplayOps.MAX_DELAY, out.steps[0].delay)
        assertEquals(5, macro.steps[0].delay)
        assertEquals(0, ReplayOps.setDelay(macro, 0, -4).steps[0].delay)
        assertEquals(macro, ReplayOps.setDelay(macro, 9, 10))
    }

    @Test
    fun renamingTrimsCapsAndKeepsTheOldNameWhenEmpty() {
        assertEquals("new", ReplayOps.rename(macro, "  new ").name)
        assertEquals("one", ReplayOps.rename(macro, "   ").name)
        assertEquals(ReplayOps.MAX_NAME, ReplayOps.rename(macro, "x".repeat(200)).name.length)
    }

    @Test
    fun foreignHostsListsEveryDomainOutsideTheSiteFamily() {
        val trip = sampleMacro(steps = listOf(clickStep("a"), navStep("https://pay.third.net/x")))
            .copy(hosts = setOf("a.com", "cdn.other.org", "www.a.com"))
        assertEquals(setOf("cdn.other.org", "pay.third.net"), ReplayOps.foreignHosts(trip, setOf("a.com")))
        assertTrue(ReplayOps.foreignHosts(macro, setOf("a.com")).isEmpty())
    }

    @Test
    fun aForeignStartUrlCounts() {
        val other = macro.copy(startUrl = "https://elsewhere.io/")
        assertEquals(setOf("elsewhere.io"), ReplayOps.foreignHosts(other, setOf("a.com")))
    }

    @Test
    fun relatedBasesAreAllowed() {
        val trip = sampleMacro(host = "instagram.com", steps = listOf(navStep("https://www.facebook.com/x")))
        assertTrue(ReplayOps.foreignHosts(trip, setOf("instagram.com", "facebook.com")).isEmpty())
        assertEquals(setOf("www.facebook.com"), ReplayOps.foreignHosts(trip, setOf("instagram.com")))
    }

    @Test
    fun onlyHttpAndHttpsAreWeb() {
        assertTrue(ReplayOps.isWeb("https://a.com"))
        assertTrue(ReplayOps.isWeb("http://a.com"))
        assertFalse(ReplayOps.isWeb("javascript:1"))
        assertFalse(ReplayOps.isWeb("intent://a"))
        assertFalse(ReplayOps.isWeb(""))
    }

    @Test
    fun sameDocIgnoresCaseSlashQueryAndFragment() {
        assertTrue(ReplayOps.sameDoc("https://A.com/x/", "https://a.com/x?q=1#top"))
        assertFalse(ReplayOps.sameDoc("https://a.com/x", "https://a.com/y"))
        assertFalse(ReplayOps.sameDoc("https://a.com/x", "https://b.com/x"))
    }

    @Test
    fun summariesNameTheTargetAndShortenTheValue() {
        assertEquals("click #go", ReplayOps.summary(clickStep("go")))
        val typed = ReplayStep(JSONObject().put("t", "input").put("sel", JSONObject().put("tx", "Name")).put("v", "a very long typed value here"))
        assertEquals("input Name = a very long type", ReplayOps.summary(typed))
        assertEquals("nav a.com/x", ReplayOps.summary(navStep("https://a.com/x")))
        assertEquals("scroll page", ReplayOps.summary(ReplayStep(JSONObject().put("t", "scroll"))))
    }
}
