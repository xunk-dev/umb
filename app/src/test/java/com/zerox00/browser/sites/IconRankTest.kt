package com.zerox00.browser.sites

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IconRankTest {
    @Test
    fun sizesListTakesTheLargest() = assertEquals(512, IconRank.declared("48x48 512x512 96x96"))

    @Test
    fun appSubdomainAsksItsParent() = assertEquals("https://telegram.org/", IconRank.parent("https://web.telegram.org/k/"))

    @Test
    fun hardEdgesAreSharpAndSoftOnesAreNot() {
        val n = IconRank.SIDE
        assertFalse(IconRank.blurry(IntArray(n * n) { if (it % n / 3 % 2 == 0) 0 else 255 }))
        assertTrue(IconRank.blurry(IntArray(n * n) { it % n }))
    }

    @Test
    fun aSharpSmallIconBeatsABlurryLargeOne() =
        assertTrue(IconRank.score(180, 180, false, 256) > IconRank.score(512, 512, true, 256))
}
