package com.zerox00.browser.designsystem

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class IconSetTest {
    private val dir = File("src/main/java/com/zerox00/browser/designsystem/icons")

    private fun camel(name: String) = name.split("_").joinToString("") { it.lowercase().replaceFirstChar(Char::uppercase) }

    @Test
    fun everyIconHasAShapeAndADispatchEntry() {
        val names = Regex("^ {4}([A-Z_]+),$", RegexOption.MULTILINE).findAll(File(dir, "AppIcon.kt").readText()).map { it.groupValues[1] }.toList()
        val shapes = dir.listFiles().orEmpty().filter { it.name.startsWith("IconShapes") }.joinToString("\n") { it.readText() }
        val painter = File(dir, "IconPainter.kt").readText()
        assertEquals("icons without a shape", emptyList<String>(), names.filter { "fun DrawScope.draw${camel(it)}(" !in shapes })
        assertEquals("icons not dispatched", emptyList<String>(), names.filter { "AppIcon.$it -> draw${camel(it)}(" !in painter })
    }
}
