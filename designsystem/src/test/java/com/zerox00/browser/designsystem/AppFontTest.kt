package com.zerox00.browser.designsystem

import com.zerox00.browser.designsystem.theme.AppFont
import com.zerox00.browser.designsystem.theme.AppType
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class AppFontTest {
    @Test
    fun displayFontIsLimitedToTitlesAndBadges() {
        listOf(AppType.hero, AppType.brand, AppType.title, AppType.badge, AppType.badgeSmall).forEach {
            assertSame(AppFont.Display, it.fontFamily)
        }
        listOf(AppType.heading, AppType.section, AppType.rowTitle, AppType.body, AppType.label, AppType.tab, AppType.small, AppType.caption).forEach {
            assertSame(AppFont.Text, it.fontFamily)
        }
    }

    @Test
    fun fontFilesHaveValidResourceNames() {
        val files = File("src/main/res/font").listFiles().orEmpty().map { it.name }.sorted()
        assertEquals(
            listOf(
                "ghost0x00_bold.ttf",
                "ghost0x00_medium.ttf",
            ),
            files,
        )
    }
}
