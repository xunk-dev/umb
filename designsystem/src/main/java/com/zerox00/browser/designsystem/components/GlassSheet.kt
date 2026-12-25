package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.Palette

private val SheetBrush = Brush.verticalGradient(
    0f to Palette.GlassFillActive,
    0.4f to Palette.SheetMid,
    1f to Color.Transparent,
)

fun Modifier.glassSheet(rim: Color = Palette.GlassOutline): Modifier =
    clip(AppShape.Sheet).background(SheetBrush).sheetRim(rim)
