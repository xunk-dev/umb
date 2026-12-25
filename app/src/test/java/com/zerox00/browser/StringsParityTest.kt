package com.zerox00.browser

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class StringsParityTest {
    private fun names(path: String): Set<String> =
        Regex("<string name=\"([^\"]+)\"").findAll(File(path).readText()).map { it.groupValues[1] }.toSet()

    @Test
    fun arabicHasEveryEnglishString() {
        val en = names("src/main/res/values/strings.xml")
        val ar = names("src/main/res/values-ar/strings.xml")
        assertEquals("missing in Arabic", emptySet<String>(), en - ar)
        assertEquals("missing in English", emptySet<String>(), ar - en)
    }
}
