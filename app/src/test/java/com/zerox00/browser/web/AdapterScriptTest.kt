package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Test

class AdapterScriptTest {
    @Test
    fun quoteEscapesWhatBreaksAScriptString() {
        assertEquals("\"plain\"", AdapterScript.quote("plain"))
        assertEquals("\"a\\\"b\"", AdapterScript.quote("a\"b"))
        assertEquals("\"a\\\\b\"", AdapterScript.quote("a\\b"))
        assertEquals("\"a\\u000ab\"", AdapterScript.quote("a\nb"))
        assertEquals("\"a\\u2028b\"", AdapterScript.quote("a\u2028b"))
    }

    @Test
    fun prefixDeclaresTheTwoGlobalsTheScriptReads() {
        assertEquals(
            "window.__mxAdapters={\"adapters\":[]};window.__mxSite=\"x\";\n",
            AdapterScript.prefixOf("{\"adapters\":[]}", "x"),
        )
    }
}
