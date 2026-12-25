package com.zerox00.browser.sound

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SoundOpsTest {
    private val base = listOf(SoundEntry("a", "A", 10), SoundEntry("b", "B", 20, 150))

    @Test
    fun renameTrimsAndIgnoresBlank() {
        assertEquals("New", SoundOps.rename(base, "a", "  New ")[0].name)
        assertEquals(base, SoundOps.rename(base, "a", "   "))
        assertEquals("B", SoundOps.rename(base, "a", "x")[1].name)
    }

    @Test
    fun removeDropsOnlyThatSound() {
        assertEquals(listOf("b"), SoundOps.remove(base, "a").map { it.id })
    }

    @Test
    fun gainStaysInsideBounds() {
        assertEquals(110, SoundOps.setGain(base, "a", 110)[0].gain)
        assertEquals(SoundOps.MAX_GAIN, SoundOps.setGain(base, "b", 500)[1].gain)
        assertEquals(SoundOps.MIN_GAIN, SoundOps.setGain(base, "a", -500)[0].gain)
        assertEquals(150, SoundOps.setGain(base, "a", 110)[1].gain)
    }

    @Test
    fun boostOnlyAboveFullVolume() {
        assertEquals(0, SoundOps.boostMillibels(50))
        assertEquals(0, SoundOps.boostMillibels(100))
        assertEquals(352, SoundOps.boostMillibels(150))
        assertEquals(602, SoundOps.boostMillibels(200))
    }

    @Test
    fun gainAtMapsTheSliderToSteps() {
        assertEquals(100, SoundOps.gainAt(0.5f))
        assertEquals(SoundOps.MIN_GAIN, SoundOps.gainAt(0f))
        assertEquals(SoundOps.MAX_GAIN, SoundOps.gainAt(1f))
        assertEquals(50, SoundOps.gainAt(0.26f))
        assertEquals(SoundOps.MAX_GAIN, SoundOps.gainAt(3f))
        assertEquals(SoundOps.MIN_GAIN, SoundOps.gainAt(-2f))
    }

    @Test
    fun successorIsOnlyForTheActiveSound() {
        val three = base + SoundEntry("c", "C", 30)
        assertEquals("b", SoundOps.successor(three, "a", "a")?.id)
        assertEquals("a", SoundOps.successor(three, "c", "c")?.id)
        assertNull(SoundOps.successor(three, "a", "b"))
        assertNull(SoundOps.successor(listOf(base[0]), "a", "a"))
    }

    @Test
    fun newIdSkipsTaken() {
        assertEquals("s5", SoundOps.newId(5, emptySet()))
        assertEquals("s7", SoundOps.newId(5, setOf("s5", "s6")))
    }

    @Test
    fun sizeLabelUsesKbThenMb() {
        assertEquals("1 KB", SoundOps.sizeLabel(10))
        assertEquals("512 KB", SoundOps.sizeLabel(512 * 1024L))
        assertEquals("2.5 MB", SoundOps.sizeLabel((2.5 * 1048576).toLong()))
    }

    @Test
    fun trimIsClampedAndNormalised() {
        val list = listOf(SoundEntry("a", "A", 10, durationMs = 10_000))
        val trimmed = SoundOps.setTrim(list, "a", 1_000, 4_000)[0]
        assertEquals(1_000L, trimmed.rangeStartMs)
        assertEquals(4_000L, trimmed.rangeEndMs)
        assertEquals(3_000L, trimmed.playMs)
        val tight = SoundOps.setTrim(list, "a", 9_900, 9_950)[0]
        assertEquals(SoundOps.MIN_TRIM_MS, tight.rangeEndMs - tight.rangeStartMs)
        val full = SoundOps.setTrim(list, "a", -5, 99_000)[0]
        assertEquals(0L, full.trimEndMs)
        assertEquals(10_000L, full.rangeEndMs)
    }

    @Test
    fun trimIgnoredWhenDurationUnknown() {
        val list = listOf(SoundEntry("a", "A", 10))
        assertEquals(list, SoundOps.setTrim(list, "a", 100, 500))
        assertEquals(0L, list[0].playMs)
    }

    @Test
    fun newDurationResetsTrim() {
        val list = SoundOps.setTrim(listOf(SoundEntry("a", "A", 10, durationMs = 10_000)), "a", 1_000, 4_000)
        val changed = SoundOps.withDuration(list, "a", 8_000)[0]
        assertEquals(0L, changed.trimStartMs)
        assertEquals(8_000L, changed.rangeEndMs)
    }

    @Test
    fun durationLabelShowsMinutesSecondsTenths() {
        assertEquals("0:00.0", SoundOps.durationLabel(0))
        assertEquals("0:03.2", SoundOps.durationLabel(3_250))
        assertEquals("1:05.0", SoundOps.durationLabel(65_000))
    }

    @Test
    fun cutOnlyWhenTheRangeIsNarrowerThanTheSound() {
        val whole = SoundEntry("a", "A", 10, durationMs = 10_000)
        assertEquals(false, whole.isCut)
        assertEquals("a", whole.pageId)
        val trimmed = SoundOps.setTrim(listOf(whole), "a", 1_000, 4_000)[0]
        assertEquals(true, trimmed.isCut)
        assertEquals("a@1000-4000", trimmed.pageId)
        val tail = SoundOps.setTrim(listOf(whole), "a", 0, 9_000)[0]
        assertEquals(true, tail.isCut)
        val short = SoundEntry("b", "B", 10, durationMs = 400, trimStartMs = 100, trimEndMs = 300)
        assertEquals(false, short.isCut)
    }
}
