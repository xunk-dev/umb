package com.zerox00.browser.sites

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconFitTest {
    private val side = 64
    private val blue = 0xFF0A66C2.toInt()
    private val white = -1

    private fun fit(color: (Int, Int) -> Int): IconFit =
        IconFit.of(IntArray(side * side) { color(it % side, it / side) }, side, side)

    @Test
    fun aSquarePlateLosesItsMarginAndKeepsItsColor() {
        val fit = fit { x, y -> if (x !in 6..57 || y !in 6..57) 0 else if (x in 24..40 && y in 24..40) white else blue }
        assertEquals(6, fit.left)
        assertEquals(52, fit.side)
        assertEquals(blue, fit.plate)
        assertEquals(1f, fit.scale, 0f)
    }

    @Test
    fun aFreeGlyphGetsPadding() {
        val fit = fit { x, y -> if (x in 28..35 || y in 28..35) blue else 0 }
        assertNull(fit.plate)
        assertEquals(0.68f, fit.scale, 0f)
    }
}
