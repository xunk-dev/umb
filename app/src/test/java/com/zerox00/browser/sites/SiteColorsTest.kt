package com.zerox00.browser.sites

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteColorsTest {
    private fun channel(value: Int): Double {
        val v = value / 255.0
        return if (v <= 0.04045) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }

    private fun luminance(color: Int): Double =
        0.2126 * channel((color shr 16) and 0xFF) +
            0.7152 * channel((color shr 8) and 0xFF) +
            0.0722 * channel(color and 0xFF)

    @Test
    fun everySwatchIsVisibleOnInk() {
        val ink = luminance(0xFF0A0A0B.toInt())
        SiteColors.All.forEach { color ->
            val ratio = (luminance(color) + 0.05) / (ink + 0.05)
            assertTrue(ratio >= 2.7)
        }
    }

    @Test
    fun oldBrightColoursSnapToTheMutedSet() {
        assertEquals(SiteColors.Wine, SiteColors.normalize(0xFFB33E86.toInt()))
        assertEquals(SiteColors.Steel, SiteColors.normalize(0xFF2E6FB3.toInt()))
        assertEquals(SiteColors.Moss, SiteColors.normalize(0xFF2E9E6B.toInt()))
    }

    @Test
    fun mutedColoursStayAsTheyAre() {
        SiteColors.All.forEach { assertEquals(it, SiteColors.normalize(it)) }
    }
}
