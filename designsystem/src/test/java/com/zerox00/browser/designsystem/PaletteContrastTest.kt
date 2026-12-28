package com.zerox00.browser.designsystem

import androidx.compose.ui.graphics.Color
import com.zerox00.browser.designsystem.theme.Palette
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteContrastTest {
    private fun channel(value: Float): Double {
        val v = value.toDouble()
        return if (v <= 0.04045) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun primaryTextIsReadableOnInk() {
        assertTrue(ratio(Palette.Snow, Palette.Ink) >= 7.0)
    }

    @Test
    fun secondaryAndMutedTextAreReadableOnBothSurfaces() {
        assertTrue(ratio(Palette.Ash, Palette.Ink) >= 4.5)
        assertTrue(ratio(Palette.Ash, Palette.Graphite) >= 4.5)
        assertTrue(ratio(Palette.Fog, Palette.Ink) >= 4.5)
        assertTrue(ratio(Palette.Fog, Palette.Graphite) >= 4.5)
    }

    @Test
    fun emberIconsAreVisibleOnDarkSurfaces() {
        assertTrue(ratio(Palette.Ember, Palette.Ink) >= 3.0)
        assertTrue(ratio(Palette.Ember, Palette.Graphite) >= 3.0)
    }

    @Test
    fun whiteTextIsReadableOnCrimson() {
        assertTrue(ratio(Palette.White, Palette.Crimson) >= 4.5)
    }

    @Test
    fun lightTextIsReadableOnEveryLightSurface() {
        listOf(Palette.Haze, Palette.Linen, Palette.Stone).forEach { surface ->
            assertTrue(ratio(Palette.Soot, surface) >= 7.0)
            assertTrue(ratio(Palette.Slate, surface) >= 4.5)
            assertTrue(ratio(Palette.Dusk, surface) >= 4.5)
        }
    }

    @Test
    fun lightAccentIsReadableAsTextAndIconsOnLightSurfaces() {
        listOf(Palette.Haze, Palette.Linen, Palette.Stone).forEach { surface ->
            assertTrue(ratio(Palette.Wine, surface) >= 4.5)
            assertTrue(ratio(Palette.WineBright, surface) >= 4.5)
        }
        assertTrue(ratio(Palette.White, Palette.Wine) >= 4.5)
    }

    @Test
    fun theLightBackgroundIsSoftNotWhite() {
        assertTrue(luminance(Palette.Haze) < 0.75)
        assertTrue(luminance(Palette.Haze) > 0.5)
    }

    @Test
    fun dockLabelsAndIconsAreReadableOnTheDock() {
        assertTrue(ratio(Palette.DockIdle, Palette.DockFill) >= 4.5)
        assertTrue(ratio(Palette.DockActive, Palette.DockFill) >= 3.0)
        assertTrue(ratio(Palette.White, Palette.DockFill) >= 7.0)
    }

    @Test
    fun cardSurfaceKeepsTextReadable() {
        assertTrue(ratio(Palette.Snow, Palette.Graphite) >= 7.0)
        assertTrue(ratio(Palette.Fog, Palette.Graphite) >= 4.5)
        assertTrue(ratio(Palette.Ash, Palette.Smoke) >= 4.5)
    }
}
