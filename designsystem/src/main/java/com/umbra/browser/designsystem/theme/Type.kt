package com.umbra.browser.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.umbra.browser.designsystem.R

object AppFont {
    val Display = FontFamily(
        Font(R.font.reem_kufi_medium, FontWeight.Medium),
        Font(R.font.reem_kufi_semibold, FontWeight.SemiBold),
    )

    val Text = FontFamily(
        Font(R.font.readex_pro_regular, FontWeight.Normal),
        Font(R.font.readex_pro_medium, FontWeight.Medium),
        Font(R.font.readex_pro_semibold, FontWeight.SemiBold),
    )
}

object AppType {
    val hero = TextStyle(fontFamily = AppFont.Display, fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.SemiBold)
    val brand = TextStyle(fontFamily = AppFont.Display, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold)
    val title = TextStyle(fontFamily = AppFont.Display, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold)
    val badge = TextStyle(fontFamily = AppFont.Display, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)
    val badgeSmall = TextStyle(fontFamily = AppFont.Display, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val heading = TextStyle(fontFamily = AppFont.Text, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium)
    val section = TextStyle(fontFamily = AppFont.Text, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val rowTitle = TextStyle(fontFamily = AppFont.Text, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
    val body = TextStyle(fontFamily = AppFont.Text, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)
    val label = TextStyle(fontFamily = AppFont.Text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val tab = TextStyle(fontFamily = AppFont.Text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
    val small = TextStyle(fontFamily = AppFont.Text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
    val caption = TextStyle(fontFamily = AppFont.Text, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal)
}
