package com.zerox00.browser.sites

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SvgIconTest {
    @Test
    fun readsPlainShapesAndRejectsWhatItCannotDraw() {
        val icon = SvgIcon.parse("<svg viewBox=\"0 0 8 8\"><g fill=\"#f00\"><path d=\"M0 0h8v8z\"/></g></svg>")
        assertEquals(0xFFFF0000.toInt(), icon?.shapes?.single()?.color)
        assertNull(SvgIcon.parse("<svg viewBox=\"0 0 8 8\"><path fill=\"url(#a)\" d=\"M0 0z\"/></svg>"))
    }
}
