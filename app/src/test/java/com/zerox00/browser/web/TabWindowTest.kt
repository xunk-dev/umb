package com.zerox00.browser.web

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabWindowTest {
    private val manifest = File("src/main/AndroidManifest.xml").readText()
    private val browser = manifest.substringAfter(".web.BrowserActivity").substringBefore("/>")

    @Test
    fun sitesAreNotSeparateRecentsEntries() {
        assertFalse("documentLaunchMode makes every site its own window in recents", browser.contains("documentLaunchMode"))
    }

    @Test
    fun oneBrowserWindowHostsEverySite() {
        assertTrue(browser.contains("android:launchMode=\"singleTask\""))
    }
}
