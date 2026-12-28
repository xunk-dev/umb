package com.zerox00.browser

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

object OpenCount {
    private const val ARABIC_ZERO = '٠'

    fun digits(count: Int, arabic: Boolean): String {
        val text = count.toString()
        if (!arabic) return text
        return text.map { if (it in '0'..'9') ARABIC_ZERO + (it - '0') else it }.joinToString("")
    }

    fun badge(count: Int, arabic: Boolean): String? = if (count <= 0) null else digits(count, arabic)
}

@Composable
fun arabicUi(): Boolean = LocalConfiguration.current.locales[0].language == "ar"
