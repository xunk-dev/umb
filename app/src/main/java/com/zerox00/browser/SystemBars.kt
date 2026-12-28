package com.zerox00.browser

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.toArgb
import com.zerox00.browser.designsystem.theme.AppColors

data class BarStyle(val statusDark: Boolean, val navDark: Boolean) {
    companion object {
        fun of(themeDark: Boolean, homeShown: Boolean, dockShown: Boolean) =
            BarStyle(themeDark || homeShown, themeDark || dockShown)
    }
}

private fun barStyle(dark: Boolean): SystemBarStyle =
    if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)

fun ComponentActivity.edgeToEdge(dark: Boolean, navDark: Boolean = dark) {
    enableEdgeToEdge(statusBarStyle = barStyle(dark), navigationBarStyle = barStyle(navDark))
    window.decorView.setBackgroundColor(AppColors.of(dark).background.toArgb())
}

@Composable
fun ComponentActivity.ApplyBars(dark: Boolean, navDark: Boolean = dark) {
    LaunchedEffect(dark, navDark) { edgeToEdge(dark, navDark) }
}
