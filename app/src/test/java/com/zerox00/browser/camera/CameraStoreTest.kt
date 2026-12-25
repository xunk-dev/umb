package com.zerox00.browser.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraStoreTest {
    @Test
    fun smallPicturesAreNotShrunk() {
        assertEquals(1, CameraStore.sampleFor(800, 600))
        assertEquals(1, CameraStore.sampleFor(1280, 720))
    }

    @Test
    fun largePicturesShrinkByPowersOfTwoKeepingTheLongSide() {
        assertEquals(2, CameraStore.sampleFor(4000, 3000))
        assertEquals(4, CameraStore.sampleFor(5200, 3900))
        assertEquals(8, CameraStore.sampleFor(12000, 9000))
    }

    @Test
    fun kindsRoundTripThroughTheirKey() {
        assertEquals(CameraKind.VIDEO, CameraKind.of("video"))
        assertEquals(CameraKind.IMAGE, CameraKind.of("image"))
        assertNull(CameraKind.of("other"))
        assertNull(CameraKind.of(null))
    }
}
