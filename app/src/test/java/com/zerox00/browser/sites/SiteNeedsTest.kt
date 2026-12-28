package com.zerox00.browser.sites

import org.junit.Assert.assertEquals
import org.junit.Test

class SiteNeedsTest {
    private val whatsapp = Site("id", "k", "n", "https://web.whatsapp.com/", 0)

    @Test
    fun whatsappWebAlwaysGetsADesktopIdentity() {
        assertEquals(AgentKind.DESKTOP, whatsapp.mode)
    }

    @Test
    fun otherChoicesAreKept() {
        assertEquals(AgentKind.CUSTOM, whatsapp.copy(agent = AgentKind.CUSTOM).mode)
        assertEquals(AgentKind.MOBILE, whatsapp.copy(url = "https://example.com/").mode)
    }
}
