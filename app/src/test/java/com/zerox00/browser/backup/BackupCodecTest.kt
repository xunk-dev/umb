package com.zerox00.browser.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BackupCodecTest {
    @Test
    fun everyValueTypeSurvivesARoundTrip() {
        val source = mapOf(
            "zerox_theme" to mapOf("a" to "text", "b" to true, "c" to 7, "d" to 9_000_000_000L, "e" to 1.5f, "f" to setOf("x", "y")),
        )
        val back = BackupCodec.decode(BackupCodec.encode(source))!!
        assertEquals(source["zerox_theme"], back["zerox_theme"])
    }

    @Test
    fun retiredFilesFromOldBackupsAreIgnored() {
        val text = BackupCodec.encode(mapOf("zerox_float" to mapOf("a" to true), "zerox_perf" to mapOf("b" to 1)))
        assertEquals(emptySet<String>(), BackupCodec.decode(text)!!.keys)
    }

    @Test
    fun corruptKeysAreLeftOut() {
        val text = BackupCodec.encode(mapOf("zerox_sounds" to mapOf("list" to "[]", "list_corrupt_5" to "junk")))
        assertEquals(setOf("list"), BackupCodec.decode(text)!!["zerox_sounds"]!!.keys)
    }

    @Test
    fun unknownPreferenceFilesAreRefused() {
        val text = BackupCodec.encode(mapOf("zerox_proxy" to mapOf("pass" to "x")))
        assertNull(BackupCodec.decode(text))
    }

    @Test
    fun wrongFormatOrBrokenValueIsRefused() {
        assertNull(BackupCodec.decode("{\"format\":\"other\",\"version\":1,\"prefs\":{}}"))
        assertNull(BackupCodec.decode("{\"format\":\"0x00-backup\",\"version\":1,\"prefs\":{\"zerox_theme\":{\"mode\":{\"t\":\"zz\",\"v\":1}}}}"))
        assertNull(BackupCodec.decode("not json"))
        assertNotNull(BackupCodec.decode("{\"format\":\"0x00-backup\",\"version\":1,\"prefs\":{}}"))
    }

    @Test
    fun onlyPlainSoundNamesAreAccepted() {
        assertEquals("s17", BackupZip.soundId("sounds/s17.bin"))
        assertNull(BackupZip.soundId("sounds/../x.bin"))
        assertNull(BackupZip.soundId("../sounds/s1.bin"))
        assertNull(BackupZip.soundId("sounds/a/b.bin"))
    }
}
