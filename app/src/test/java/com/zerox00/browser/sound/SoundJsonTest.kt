package com.zerox00.browser.sound

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SoundJsonTest {
    @Test
    fun aBrokenEntryDoesNotDropTheOthers() {
        val list = SoundJson.decode("[{\"id\":\"s1\",\"name\":\"a\"},{\"name\":\"x\"},{\"id\":\"s2\"}]")!!
        assertEquals(listOf("s1", "s2"), list.map { it.id })
    }

    @Test
    fun allBrokenMeansCorrupt() {
        assertNull(SoundJson.decode("[{\"name\":\"x\"}]"))
    }

    @Test
    fun anIdThatLeavesTheSoundFolderIsDropped() {
        val list = SoundJson.decode("[{\"id\":\"../../shared_prefs/x\"},{\"id\":\"s2\"}]")!!
        assertEquals(listOf("s2"), list.map { it.id })
    }
}
