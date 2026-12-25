package com.zerox00.browser.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraIndexTest {
    private val first = CameraEntry(CameraKind.VIDEO, "clip one.mp4", "a1b2c3d4", "video/mp4")
    private val second = CameraEntry(CameraKind.IMAGE, "photo.jpg", "e5f6a7b8", "image/jpeg")

    @Test
    fun entriesSurviveARoundTrip() {
        assertEquals(listOf(first, second), CameraIndex.decode(CameraIndex.encode(listOf(first, second))))
    }

    @Test
    fun emptyInputGivesNoEntries() {
        assertTrue(CameraIndex.decode(null).isEmpty())
        assertTrue(CameraIndex.decode("").isEmpty())
        assertTrue(CameraIndex.decode(CameraIndex.encode(emptyList())).isEmpty())
    }

    @Test
    fun controlCharactersInNamesAreFlattened() {
        val messy = first.copy(name = "a\tb\nc")
        val back = CameraIndex.decode(CameraIndex.encode(listOf(messy, second)))
        assertEquals(listOf(messy.copy(name = "a b c"), second), back)
    }

    @Test
    fun emptyNamesAreKept() {
        val bare = second.copy(name = "")
        assertEquals(listOf(bare), CameraIndex.decode(CameraIndex.encode(listOf(bare))))
    }

    @Test
    fun brokenRecordsAreSkipped() {
        val text = listOf("only\ttwo", "../x\timage\timage/jpeg\tbad", "ok1\taudio\tx\tn", CameraIndex.encode(listOf(second))).joinToString("\n")
        assertEquals(listOf(second), CameraIndex.decode(text))
    }

    @Test
    fun repeatedIdsKeepTheFirst() {
        val clash = second.copy(id = first.id)
        assertEquals(listOf(first), CameraIndex.decode(CameraIndex.encode(listOf(first, clash))))
    }

    @Test
    fun idsMustBeSafeFileNames() {
        assertTrue(CameraIndex.validId("a1b2c3d4"))
        assertFalse(CameraIndex.validId(""))
        assertFalse(CameraIndex.validId("../x"))
        assertFalse(CameraIndex.validId("a/b"))
        assertFalse(CameraIndex.validId("a.b"))
    }

    @Test
    fun movingAndRenamingKeepTheOtherSources() {
        val list = listOf(CameraEntry(CameraKind.IMAGE, "a", "1", "image/jpeg"), CameraEntry(CameraKind.VIDEO, "b", "2", "video/mp4"))
        assertEquals(listOf("2", "1"), CameraIndex.moved(list, "2", -1).map { it.id })
        assertEquals(list, CameraIndex.moved(list, "1", -1))
        assertEquals(listOf("new", "b"), CameraIndex.renamed(list, "1", " new ").map { it.name })
        assertEquals(list, CameraIndex.renamed(list, "1", "  "))
    }
}
