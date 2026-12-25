package com.zerox00.browser.lock

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockOpsTest {
    @Test
    fun onlyFourToEightDigitsAreValid() {
        assertTrue(LockOps.validPin("1234"))
        assertTrue(LockOps.validPin("12345678"))
        assertFalse(LockOps.validPin("123"))
        assertFalse(LockOps.validPin("123456789"))
        assertFalse(LockOps.validPin("12a4"))
        assertFalse(LockOps.validPin(""))
    }

    @Test
    fun hashMatchesOnlyTheSamePinAndSalt() {
        val salt = LockOps.newSalt()
        val hash = LockOps.hash("4821", salt)
        assertTrue(LockOps.matches("4821", salt, hash))
        assertFalse(LockOps.matches("4822", salt, hash))
        assertFalse(LockOps.matches("4821", LockOps.newSalt(), hash))
    }

    @Test
    fun hexRoundTrips() {
        val bytes = byteArrayOf(0, 1, 127, -1, -128)
        assertArrayEquals(bytes, LockOps.fromHex(LockOps.toHex(bytes)))
        assertNull(LockOps.fromHex("abc"))
        assertNull(LockOps.fromHex("zz"))
        assertNotNull(LockOps.fromHex(""))
    }

    @Test
    fun waitsGrowAfterFiveFailuresAndStopAtFifteenMinutes() {
        assertEquals(0L, LockOps.penaltyMs(4))
        assertEquals(30_000L, LockOps.penaltyMs(5))
        assertEquals(60_000L, LockOps.penaltyMs(6))
        assertEquals(15 * 60_000L, LockOps.penaltyMs(40))
    }

    @Test
    fun waitRestartsOnceAfterARebootAndThenRunsOut() {
        assertEquals(30_000L, LockOps.remainingMs(30_000L, 900_000L, 5_000L))
        assertEquals(10_000L, LockOps.remainingMs(30_000L, 5_000L, 25_000L))
        assertEquals(0L, LockOps.remainingMs(30_000L, 5_000L, 40_000L))
    }

    @Test
    fun lockReturnsOnlyAfterTheChosenDelay() {
        assertFalse(LockOps.expired(0L, 100_000L, 0L))
        assertTrue(LockOps.expired(1L, 1L, 0L))
        assertFalse(LockOps.expired(1_000L, 30_000L, 60_000L))
        assertTrue(LockOps.expired(1_000L, 61_000L, 60_000L))
    }

    @Test
    fun captureFollowsTheLockUntilChosen() {
        assertTrue(LockOps.blocksCapture(null, true))
        assertFalse(LockOps.blocksCapture(null, false))
        assertFalse(LockOps.blocksCapture(false, true))
        assertTrue(LockOps.blocksCapture(true, false))
    }

    @Test
    fun aLockedScreenIsNeverCapturable() {
        assertTrue(LockOps.secureWindow(true, false))
        assertTrue(LockOps.secureWindow(false, true))
        assertFalse(LockOps.secureWindow(false, false))
    }

    @Test
    fun onlyAllowingCaptureUnderALockNeedsThePin() {
        assertTrue(LockOps.needsPin(true, true))
        assertFalse(LockOps.needsPin(false, true))
        assertFalse(LockOps.needsPin(true, false))
    }
}
