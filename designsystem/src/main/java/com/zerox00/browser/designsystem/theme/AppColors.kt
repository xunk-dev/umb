package com.zerox00.browser.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AppColors(
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val glassFill: Color,
    val glassFillActive: Color,
    val glassBorder: Color,
    val glassBorderActive: Color,
    val outline: Color,
    val card: Color,
    val cardBorder: Color,
    val accent: Color,
    val accentBright: Color,
    val accentGlow: Color,
    val accentDot: Color,
    val accentLine: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
) {
    companion object {
        val Default = AppColors(
            background = Palette.Ink,
            surface = Palette.Graphite,
            surfaceRaised = Palette.Smoke,
            glassFill = Palette.GlassFill,
            glassFillActive = Palette.GlassFillActive,
            glassBorder = Palette.GlassBorder,
            glassBorderActive = Palette.GlassBorderActive,
            outline = Palette.GlassOutline,
            card = Palette.Graphite,
            cardBorder = Palette.GlassBorder,
            accent = Palette.Crimson,
            accentBright = Palette.Ember,
            accentGlow = Palette.EmberGlow,
            accentDot = Palette.EmberDot,
            accentLine = Palette.EmberLine,
            onAccent = Palette.White,
            textPrimary = Palette.Snow,
            textSecondary = Palette.Ash,
            textMuted = Palette.Fog,
        )

        val Light = AppColors(
            background = Palette.Haze,
            surface = Palette.Linen,
            surfaceRaised = Palette.Stone,
            glassFill = Palette.ShadeFill,
            glassFillActive = Palette.ShadeFillActive,
            glassBorder = Palette.ShadeBorder,
            glassBorderActive = Palette.ShadeBorderActive,
            outline = Palette.ShadeOutline,
            card = Palette.Linen,
            cardBorder = Palette.ShadeBorder,
            accent = Palette.Wine,
            accentBright = Palette.WineBright,
            accentGlow = Palette.WineGlow,
            accentDot = Palette.WineBright,
            accentLine = Palette.WineBright,
            onAccent = Palette.White,
            textPrimary = Palette.Soot,
            textSecondary = Palette.Slate,
            textMuted = Palette.Dusk,
        )

        fun of(dark: Boolean): AppColors = if (dark) Default else Light
    }
}

val LocalAppColors = staticCompositionLocalOf { AppColors.Default }
