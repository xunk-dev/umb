package com.umbra.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class HeroNameTest {
    @Test
    fun shortNamesUseTheHeroSize() {
        assertEquals(HeroSize.HERO, HeroName.size("واتساب"))
        assertEquals(HeroSize.HERO, HeroName.size("X"))
    }

    @Test
    fun mediumNamesStepDownToTheBrandSize() {
        assertEquals(HeroSize.BRAND, HeroName.size("Instagram"))
        assertEquals(HeroSize.BRAND, HeroName.size("إنستغرام"))
    }

    @Test
    fun longNamesUseTheTitleSize() {
        assertEquals(HeroSize.TITLE, HeroName.size("Self check of the mic"))
    }

    @Test
    fun spacesAroundTheNameAreIgnored() {
        assertEquals(HeroSize.HERO, HeroName.size("  Slack  "))
    }
}
