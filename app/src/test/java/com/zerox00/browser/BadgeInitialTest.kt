package com.zerox00.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class BadgeInitialTest {
    @Test
    fun arabicArticleIsSkipped() {
        assertEquals("\u0641", badgeInitial("\u0627\u0644\u0641\u062D\u0635 \u0627\u0644\u0630\u0627\u062A\u064A"))
    }

    @Test
    fun aNameThatOnlyStartsWithAlifKeepsIt() {
        assertEquals("\u0627", badgeInitial("\u0627\u062E\u062A\u0628\u0627\u0631 \u0627\u0644\u0645\u0627\u064A\u0643"))
    }

    @Test
    fun latinNamesAreUpperCased() {
        assertEquals("X", badgeInitial("x"))
        assertEquals("T", badgeInitial(" telegram"))
    }

    @Test
    fun emptyNamesGiveNothing() {
        assertEquals("", badgeInitial(""))
    }
}
