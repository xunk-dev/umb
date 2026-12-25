package com.zerox00.browser.editor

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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class EditorGlyph(val data: String) {
    IMAGES(
        "M6.5 3h11A3.5 3.5 0 0 1 21 6.5v11a3.5 3.5 0 0 1-3.5 3.5h-11A3.5 3.5 0 0 1 3 17.5v-11A3.5 3.5 0 0 1 6.5 3z " +
        "M8.6 7.4a1.6 1.6 0 1 0 0 3.2 1.6 1.6 0 0 0 0-3.2z " +
        "M3.4 17.2l4.4-4.3a2 2 0 0 1 2.8 0l3.6 3.5a2 2 0 0 0 2.8 0l3.6-3.4",
    ),
    VIDEO(
        "M4.5 6.5h8A2.5 2.5 0 0 1 15 9v6a2.5 2.5 0 0 1-2.5 2.5h-8A2.5 2.5 0 0 1 2 15V9a2.5 2.5 0 0 1 2.5-2.5z " +
        "M15 10.3l4.7-2.7a.9.9 0 0 1 1.3.8v7.2a.9.9 0 0 1-1.3.8L15 13.7",
    ),
    FEED(
        "M5.5 3.5h13a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2z " +
        "M3.5 16.5h17 " +
        "M3.5 20.5h9.5",
    ),
    ADS(
        "M4.5 8.8H7L16.5 4.5v15L7 15.2H4.5A1.5 1.5 0 0 1 3 13.7v-3.4a1.5 1.5 0 0 1 1.5-1.5z " +
        "M8.5 15.6l1.1 4.2 " +
        "M20 9.2a4 4 0 0 1 0 5.6",
    ),
    PASTE(
        "M8.5 4.5H7A2.5 2.5 0 0 0 4.5 7v12A2.5 2.5 0 0 0 7 21.5h10a2.5 2.5 0 0 0 2.5-2.5V7A2.5 2.5 0 0 0 17 4.5h-1.5 " +
        "M9.5 2.5h5a1 1 0 0 1 1 1v2a1 1 0 0 1-1 1h-5a1 1 0 0 1-1-1v-2a1 1 0 0 1 1-1z " +
        "M8.5 12.5h7 " +
        "M8.5 16.5h4.5",
    ),
    PHONE(
        "M8 2.5h8A2.5 2.5 0 0 1 18.5 5v14a2.5 2.5 0 0 1-2.5 2.5H8A2.5 2.5 0 0 1 5.5 19V5A2.5 2.5 0 0 1 8 2.5z " +
        "M10.3 18.5h3.4",
    ),
    DESKTOP(
        "M5 3.5h14A2.5 2.5 0 0 1 21.5 6v8.5a2.5 2.5 0 0 1-2.5 2.5H5a2.5 2.5 0 0 1-2.5-2.5V6A2.5 2.5 0 0 1 5 3.5z " +
        "M8.5 20.5h7 " +
        "M12 17v3.5",
    ),
    CUSTOM(
        "M8.5 7.5L4 12l4.5 4.5 " +
        "M15.5 7.5L20 12l-4.5 4.5 " +
        "M13.3 5.5l-2.6 13",
    ),
    GLOBE(
        "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z " +
        "M3 12h18 " +
        "M12 3c3.2 3.2 3.2 14.8 0 18 " +
        "M12 3c-3.2 3.2-3.2 14.8 0 18",
    ),
    LINK(
        "M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1 " +
        "M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1",
    ),
    CHEVRON("M6.5 9.5l5.5 5.5 5.5-5.5"),
}

@Composable
fun GlyphView(glyph: EditorGlyph, tint: Color, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val path = remember(glyph) { PathParser().parsePathString(glyph.data).toPath() }
    Canvas(modifier.size(size)) {
        scale(this.size.minDimension / 24f, pivot = Offset.Zero) {
            drawPath(path, tint, style = Stroke(1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
