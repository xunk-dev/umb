package com.umbra.browser

import androidx.compose.ui.text.TextStyle
import com.umbra.browser.designsystem.theme.AppType

internal enum class HeroSize { HERO, BRAND, TITLE }

internal object HeroName {
    private const val HERO_MAX = 6
    private const val BRAND_MAX = 10

    fun size(name: String): HeroSize {
        val length = name.trim().length
        return when {
            length <= HERO_MAX -> HeroSize.HERO
            length <= BRAND_MAX -> HeroSize.BRAND
            else -> HeroSize.TITLE
        }
    }

    fun style(name: String): TextStyle = when (size(name)) {
        HeroSize.HERO -> AppType.hero
        HeroSize.BRAND -> AppType.brand
        HeroSize.TITLE -> AppType.title
    }
}
