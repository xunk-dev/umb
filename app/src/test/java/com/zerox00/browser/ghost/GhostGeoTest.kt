package com.zerox00.browser.ghost

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GhostGeoTest {
    private val zones = setOf("Europe/Berlin", "America/New_York", "Asia/Tokyo")

    @Test
    fun takesTheZoneAndTheFirstLanguage() {
        val guess = GhostGeo.parse("{\"ip\":\"1.2.3.4\",\"timezone\":\"Europe/Berlin\",\"languages\":\"de-DE,en,fr\"}", zones)
        assertEquals(GhostGuess("Europe/Berlin", "de-DE"), guess)
    }

    @Test
    fun skipsLanguageEntriesThatAreNotTags() {
        val guess = GhostGeo.parse("{\"timezone\":\"Asia/Tokyo\",\"languages\":\"???,ja,en\"}", zones)
        assertEquals("ja", guess?.lang)
    }

    @Test
    fun keepsAnEmptyLanguageWhenThereIsNone() {
        assertEquals("", GhostGeo.parse("{\"timezone\":\"America/New_York\"}", zones)?.lang)
    }

    @Test
    fun anUnknownZoneGivesNothing() {
        assertNull(GhostGeo.parse("{\"timezone\":\"Mars/Base\",\"languages\":\"en\"}", zones))
        assertNull(GhostGeo.parse("{\"languages\":\"en\"}", zones))
    }

    @Test
    fun brokenOrErrorAnswersGiveNothing() {
        assertNull(GhostGeo.parse("not json", zones))
        assertNull(GhostGeo.parse("{\"error\":true,\"reason\":\"RateLimited\"}", zones))
    }
}
