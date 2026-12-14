package com.umbra.browser.sound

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
}
