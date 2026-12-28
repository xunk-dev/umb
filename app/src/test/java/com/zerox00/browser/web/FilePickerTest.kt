package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Test

class FilePickerTest {
    @Test
    fun keepsMimeTypesAndOpensEverythingForExtensions() {
        assertEquals(listOf("image/*", "video/mp4"), FilePicker.mimeTypes(arrayOf("image/*,video/mp4")))
        assertEquals(emptyList<String>(), FilePicker.mimeTypes(arrayOf("image/*", ".pdf")))
    }
}
