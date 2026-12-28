package com.zerox00.browser.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class PastedLinkTest {
    @Test
    fun keepsPlainLink() {
        assertEquals("example.com/chat", pastedLink("  example.com/chat \n"))
    }

    @Test
    fun takesLinkOutOfSharedText() {
        assertEquals("https://t.me/zerox", pastedLink("Join me: https://t.me/zerox."))
        assertEquals("https://t.me/zerox", pastedLink("الرابط:https://t.me/zerox، جرّبه"))
        assertEquals("web.telegram.org/a", pastedLink("افتح (web.telegram.org/a) الآن"))
    }

    @Test
    fun leavesTextWithoutLink() {
        assertEquals("see e.g. this", pastedLink("see e.g. this"))
        assertEquals("مرحبا", pastedLink("مرحبا"))
    }
}
