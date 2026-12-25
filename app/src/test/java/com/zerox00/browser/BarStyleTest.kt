package com.zerox00.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class BarStyleTest {
    @Test
    fun lightThemeOnHomeKeepsLightIconsOnBothBars() {
        assertEquals(BarStyle(true, true), BarStyle.of(false, true, true))
    }

    @Test
    fun lightThemeOnOtherTabsKeepsTheStatusBarLightButTheDockBarDark() {
        assertEquals(BarStyle(false, true), BarStyle.of(false, false, true))
    }

    @Test
    fun lightThemeInTheEditorOrLockFollowsTheTheme() {
        assertEquals(BarStyle(false, false), BarStyle.of(false, false, false))
    }

    @Test
    fun darkThemeIsAlwaysDark() {
        assertEquals(BarStyle(true, true), BarStyle.of(true, false, false))
        assertEquals(BarStyle(true, true), BarStyle.of(true, true, true))
    }
}
