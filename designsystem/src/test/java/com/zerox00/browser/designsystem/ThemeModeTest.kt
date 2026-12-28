package com.zerox00.browser.designsystem

import com.zerox00.browser.designsystem.theme.AppColors
import com.zerox00.browser.designsystem.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test
    fun anUnknownOrMissingKeyFallsBackToDark() {
        assertEquals(ThemeMode.DARK, ThemeMode.of(null))
        assertEquals(ThemeMode.DARK, ThemeMode.of("sepia"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.of("light"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.of("system"))
    }

    @Test
    fun onlySystemFollowsTheDevice() {
        assertTrue(ThemeMode.DARK.dark(false))
        assertFalse(ThemeMode.LIGHT.dark(true))
        assertTrue(ThemeMode.SYSTEM.dark(true))
        assertFalse(ThemeMode.SYSTEM.dark(false))
    }

    @Test
    fun theColorSetFollowsTheFlag() {
        assertEquals(AppColors.Default, AppColors.of(true))
        assertEquals(AppColors.Light, AppColors.of(false))
    }
}
