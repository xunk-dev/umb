package com.umbra.browser.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

object Theme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current
}

@Composable
fun UmbraTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppColors provides AppColors.of(dark)) {
        content()
    }
}
