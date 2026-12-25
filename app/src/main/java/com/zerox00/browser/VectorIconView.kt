package com.zerox00.browser

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.sites.VectorIcon

@Composable
fun VectorIconView(icon: VectorIcon, modifier: Modifier = Modifier) {
    val light = Theme.colors.textPrimary
    val paths = remember(icon) {
        icon.shapes.mapNotNull { shape ->
            runCatching {
                val path = PathParser().parsePathString(shape.path).toPath()
                path.fillType = if (shape.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero
                path to Color(shape.color)
            }.getOrNull()
        }
    }
    val dark = paths.all { it.second.luminance() < 0.05f }
    Canvas(modifier) {
        val factor = minOf(size.width / icon.width, size.height / icon.height)
        withTransform({
            translate((size.width - icon.width * factor) / 2, (size.height - icon.height * factor) / 2)
            scale(factor, factor, androidx.compose.ui.geometry.Offset.Zero)
            translate(-icon.x, -icon.y)
        }) {
            paths.forEach { (path, color) -> drawPath(path, if (dark) light else color) }
        }
    }
}
