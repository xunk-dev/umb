package com.umbra.browser.designsystem

import com.umbra.browser.designsystem.theme.AppFont
import com.umbra.browser.designsystem.theme.AppType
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
                "readex_pro_medium.ttf",
                "readex_pro_regular.ttf",
                "readex_pro_semibold.ttf",
                "reem_kufi_medium.ttf",
                "reem_kufi_semibold.ttf",
            ),
            files,
        )
    }
}
