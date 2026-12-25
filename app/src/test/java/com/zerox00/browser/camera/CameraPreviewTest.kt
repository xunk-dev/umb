package com.zerox00.browser.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraPreviewTest {
    @Test
    fun theFrameIsWideOrTall() {
        assertEquals(4f / 3f, CameraPreview.aspect(false), 0.0001f)
        assertEquals(3f / 4f, CameraPreview.aspect(true), 0.0001f)
    }

    @Test
    fun smallFramesKeepTheirSize() {
        assertEquals(1f, CameraPreview.side(640, 480), 0f)
        assertEquals(1f, CameraPreview.side(0, 0), 0f)
    }

    @Test
    fun bigFramesShrinkSoTheLongSideFitsTheLimit() {
        val scale = CameraPreview.side(1920, 1080)
        assertEquals(0.5f, scale, 0.0001f)
        assertTrue(1920 * scale <= 960.5f)
    }
}
