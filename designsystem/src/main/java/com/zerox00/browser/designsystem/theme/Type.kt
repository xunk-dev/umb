package com.zerox00.browser.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zerox00.browser.designsystem.R

object AppFont {
    private val Ghost = FontFamily(
        Font(R.font.ghost0x00_medium, FontWeight.Normal),
        Font(R.font.ghost0x00_medium, FontWeight.Medium),
        Font(R.font.ghost0x00_bold, FontWeight.SemiBold),
        Font(R.font.ghost0x00_bold, FontWeight.Bold),
    )

    private val Ruqaa = FontFamily(Font(R.font.aref_ruqaa_bold, FontWeight.SemiBold))

    val Brand: FontFamily = Ghost

    val Display: FontFamily = Ruqaa

    val Text: FontFamily = FontFamily.Default
}

object AppType {
    val hero = TextStyle(fontFamily = AppFont.Display, fontSize = 46.sp, lineHeight = 68.sp, fontWeight = FontWeight.SemiBold)
    val brand = TextStyle(fontFamily = AppFont.Display, fontSize = 34.sp, lineHeight = 50.sp, fontWeight = FontWeight.SemiBold)
    val title = TextStyle(fontFamily = AppFont.Display, fontSize = 28.sp, lineHeight = 42.sp, fontWeight = FontWeight.SemiBold)
    val badge = TextStyle(fontFamily = AppFont.Display, fontSize = 23.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold)
    val badgeSmall = TextStyle(fontFamily = AppFont.Display, fontSize = 20.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold)
    val heading = TextStyle(fontFamily = AppFont.Text, fontSize = 19.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium)
    val section = TextStyle(fontFamily = AppFont.Text, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)
    val rowTitle = TextStyle(fontFamily = AppFont.Text, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium)
    val body = TextStyle(fontFamily = AppFont.Text, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal)
    val label = TextStyle(fontFamily = AppFont.Text, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium)
    val tab = TextStyle(fontFamily = AppFont.Text, fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)
    val small = TextStyle(fontFamily = AppFont.Text, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)
    val caption = TextStyle(fontFamily = AppFont.Text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal)
}
