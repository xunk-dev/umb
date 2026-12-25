package com.zerox00.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OpenCountTest {
    @Test
    fun noBadgeWhenNothingIsOpen() {
        assertNull(OpenCount.badge(0, false))
        assertNull(OpenCount.badge(-3, true))
    }

    @Test
    fun badgeShowsTheCountInLatinDigits() {
        assertEquals("7", OpenCount.badge(7, false))
        assertEquals("12", OpenCount.badge(12, false))
    }

    @Test
    fun badgeShowsArabicIndicDigitsInArabic() {
        assertEquals("\u0667", OpenCount.badge(7, true))
        assertEquals("\u0661\u0662", OpenCount.badge(12, true))
    }

    @Test
    fun digitsKeepZeroAndFollowTheLanguage() {
        assertEquals("0", OpenCount.digits(0, false))
        assertEquals("\u0660", OpenCount.digits(0, true))
        assertEquals("\u0661\u0660", OpenCount.digits(10, true))
    }
}
