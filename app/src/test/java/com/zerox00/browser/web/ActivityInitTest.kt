package com.zerox00.browser.web

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityInitTest {
    private val fieldInit = Regex("^ {4}(private |internal )?val \\w+ *(:[^=]+)? *= *[^\\n]*\\bactivity\\.(applicationContext|resources|packageManager|getSystemService|getString)")

    @Test
    fun activityHelpersDoNotTouchContextWhileConstructing() {
        val dir = File("src/main/java/com/zerox00/browser/web")
        val bad = dir.listFiles().orEmpty().filter { it.extension == "kt" }.flatMap { f ->
            f.readLines().withIndex().filter { fieldInit.containsMatchIn(it.value) }.map { f.name + ":" + (it.index + 1) }
        }
        assertTrue("context used in a field initializer: $bad", bad.isEmpty())
    }
}
