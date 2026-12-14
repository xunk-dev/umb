package com.umbra.browser.floating

import com.umbra.browser.designsystem.components.MicPlacement
import com.umbra.browser.designsystem.components.MicVisual
import com.umbra.browser.web.MicState
import org.junit.Assert.assertEquals
import org.junit.Test

class FloatOpsTest {
    @Test
    fun sizeAndAlphaStayInBounds() {
        val base = FloatPrefs()
        assertEquals(60, FloatOps.stepSize(base, 6).sizeDp)
        assertEquals(FloatOps.MAX_SIZE, FloatOps.stepSize(base, 500).sizeDp)
        assertEquals(FloatOps.MIN_SIZE, FloatOps.stepSize(base, -500).sizeDp)
        assertEquals(90, FloatOps.stepAlpha(base, -10).alphaPct)
        assertEquals(FloatOps.MIN_ALPHA, FloatOps.stepAlpha(base, -500).alphaPct)
        assertEquals(FloatOps.MAX_ALPHA, FloatOps.stepAlpha(base, 500).alphaPct)
        assertEquals(0.9f, FloatOps.stepAlpha(base, -10).alpha, 0.001f)
    }

    @Test
    fun positionIsClampedAndResettable() {
        val moved = FloatOps.moved(FloatPrefs(), 2f, -1f)
        assertEquals(1f, moved.fx, 0f)
        assertEquals(0f, moved.fy, 0f)
        val reset = FloatOps.resetPosition(moved)
        assertEquals(MicPlacement.UNSET, reset.fx, 0f)
        assertEquals(MicPlacement.UNSET, reset.fy, 0f)
        assertEquals(moved.sizeDp, reset.sizeDp)
    }

    @Test
    fun sanitizeFixesBadStoredValues() {
        val fixed = FloatOps.sanitize(FloatPrefs(sizeDp = 5, alphaPct = 500, fx = -9f, fy = 4f))
        assertEquals(FloatOps.MIN_SIZE, fixed.sizeDp)
        assertEquals(FloatOps.MAX_ALPHA, fixed.alphaPct)
        assertEquals(MicPlacement.UNSET, fixed.fx, 0f)
        assertEquals(1f, fixed.fy, 0f)
    }

    @Test
    fun micStatesMapToFourVisuals() {
        assertEquals(MicVisual.READY, MicVisuals.of(MicState.IDLE, false))
        assertEquals(MicVisual.RECORDING, MicVisuals.of(MicState.OPEN, false))
        assertEquals(MicVisual.RECORDING, MicVisuals.of(MicState.PLAYING, false))
        assertEquals(MicVisual.SENT, MicVisuals.of(MicState.ENDED, false))
        assertEquals(MicVisual.FAILED, MicVisuals.of(MicState.FAILED, false))
        assertEquals(MicVisual.READY, MicVisuals.of(MicState.ENDED, true))
        assertEquals(MicVisual.READY, MicVisuals.of(MicState.FAILED, true))
    }
}
