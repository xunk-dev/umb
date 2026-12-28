package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.Palette

private const val HOOD = "M23 7C12 9 10 22 9 37q14 6 28 0C36 22 34 9 23 7z"
private const val GRID = 46f

@Composable
fun MascotMark(modifier: Modifier = Modifier, size: Dp = 46.dp) {
    val hood = remember { PathParser().parsePathString(HOOD).toPath() }
    Canvas(modifier.size(size)) {
        val unit = this.size.width / GRID
        scale(unit, unit, Offset.Zero) { markBody(hood) }
    }
}

private fun DrawScope.markBody(hood: Path) {
    drawRoundRect(Palette.MarkPlate, size = Size(GRID, GRID), cornerRadius = CornerRadius(15f))
    drawPath(hood, Palette.MarkHood)
    drawOval(Palette.MarkFace, Offset(14f, 14f), Size(18f, 20f))
    eyeAt(19.5f)
    eyeAt(26.5f)
}

private fun DrawScope.eyeAt(x: Float) {
    drawOval(Color.White, Offset(x - 1.8f, 23f - 2.8f), Size(3.6f, 5.6f))
}
