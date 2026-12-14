package com.umbra.browser.designsystem

import com.umbra.browser.designsystem.components.MicPlacement
import org.junit.Assert.assertEquals
import org.junit.Test

class MicPlacementTest {
    @Test
    fun pixelsStayInsideTheMargins() {
        assertEquals(16f, MicPlacement.toPx(0f, 400f, 54f, 16f), 0.001f)
        assertEquals(400f - 54f - 16f, MicPlacement.toPx(1f, 400f, 54f, 16f), 0.001f)
        assertEquals(16f, MicPlacement.toPx(-3f, 400f, 54f, 16f), 0.001f)
        assertEquals(400f - 54f - 16f, MicPlacement.toPx(7f, 400f, 54f, 16f), 0.001f)
    }

    @Test
    fun fractionRoundTripsAndClamps() {
        val px = MicPlacement.toPx(0.4f, 800f, 54f, 16f)
        assertEquals(0.4f, MicPlacement.toFraction(px, 800f, 54f, 16f), 0.001f)
        assertEquals(0f, MicPlacement.toFraction(-50f, 800f, 54f, 16f), 0f)
        assertEquals(1f, MicPlacement.toFraction(5000f, 800f, 54f, 16f), 0f)
    }

    @Test
    fun tinyContainerDoesNotBreak() {
        assertEquals(0f, MicPlacement.range(40f, 54f, 16f), 0f)
        assertEquals(16f, MicPlacement.toPx(0.5f, 40f, 54f, 16f), 0f)
        assertEquals(1f, MicPlacement.toFraction(10f, 40f, 54f, 16f), 0f)
    }

    @Test
    fun unsetFractionUsesTheEndSide() {
        assertEquals(1f, MicPlacement.resolve(MicPlacement.UNSET, 1f), 0f)
        assertEquals(0f, MicPlacement.resolve(MicPlacement.UNSET, 0f), 0f)
        assertEquals(0.3f, MicPlacement.resolve(0.3f, 1f), 0f)
        assertEquals(1f, MicPlacement.resolve(4f, 0f), 0f)
    }
}
