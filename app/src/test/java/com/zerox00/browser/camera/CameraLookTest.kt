package com.zerox00.browser.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraLookTest {
    @Test
    fun defaultsChangeNothing() {
        val look = CameraLook()
        assertEquals(look, look.tidy())
        assertEquals(1f, look.zoom, 0f)
        assertEquals(0, look.turn)
        assertTrue(look.loop)
    }

    @Test
    fun turningCyclesThroughQuarters() {
        var look = CameraLook()
        val seen = (1..4).map { look = look.turned(); look.turn }
        assertEquals(listOf(90, 180, 270, 0), seen)
    }

    @Test
    fun outOfRangeValuesAreBroughtBack() {
        val look = CameraLook(zoom = 9f, turn = -90, speed = 0.1f).tidy()
        assertEquals(CameraLook.MAX_ZOOM, look.zoom, 0f)
        assertEquals(270, look.turn)
        assertEquals(CameraLook.MIN_SPEED, look.speed, 0f)
    }

    @Test
    fun offQuarterTurnsRoundDown() {
        assertEquals(90, CameraLook(turn = 100).tidy().turn)
        assertEquals(0, CameraLook(turn = 360).tidy().turn)
    }

    @Test
    fun everyOfferedChoiceIsInRange() {
        assertTrue(CameraLook.ZOOMS.all { it in CameraLook.MIN_ZOOM..CameraLook.MAX_ZOOM })
        assertTrue(CameraLook.SPEEDS.all { it in CameraLook.MIN_SPEED..CameraLook.MAX_SPEED })
    }
}
