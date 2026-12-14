package com.umbra.browser.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

enum class EditorGlyph(val data: String) {
    IMAGES("M4 5h16v14H4z M4 16l5-5 4 4 3-3 4 4"),
    VIDEO("M4 6h11v12H4z M15 10l5-3v10l-5-3"),
    FEED("M5 6h14 M5 12h14 M5 18h9"),
    ADS("M4 10v4l11 4V6z M18 10v4"),
    PASTE("M9 4h6v3H9z M7 5H5v15h14V5h-2"),
    PHONE("M7 3h10v18H7z M11 18h2"),
    DESKTOP("M3 5h18v11H3z M9 20h6"),
    CUSTOM("M9 7l-5 5 5 5 M15 7l5 5-5 5"),
}

@Composable
fun GlyphView(glyph: EditorGlyph, tint: Color) {
    val path = remember(glyph) { PathParser().parsePathString(glyph.data).toPath() }
    Canvas(Modifier.size(22.dp)) {
        scale(size.minDimension / 24f, pivot = Offset.Zero) {
            drawPath(path, tint, style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
