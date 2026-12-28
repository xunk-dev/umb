package com.zerox00.browser.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
fun ArtTile(title: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit, art: @Composable () -> Unit) {
    val colors = Theme.colors
    Column(
        modifier
            .heightIn(min = 128.dp)
            .clip(AppShape.Hub)
            .background(colors.card, AppShape.Hub)
            .border(1.dp, colors.cardBorder, AppShape.Hub)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.fillMaxWidth().height(64.dp)) { art() }
        AppText(title, style = AppType.label.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
        AppText(value, style = AppType.caption, color = colors.textMuted, maxLines = 1)
    }
}

private const val MOON = "M20.5 14.2A8.5 8.5 0 1 1 9.8 3.5a7 7 0 0 0 10.7 10.7Z"
private const val SPARK = "M17.5 3.5v4M15.5 5.5h4"
private const val SUN = "M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0-8Z"
private const val RAYS = "M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M18.7 5.3l-1.4 1.4M6.7 17.3l-1.4 1.4"
private const val MIC_BODY = "M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3Z"
private const val MIC_STAND = "M5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21M8.5 21h7"
private const val BELL_BODY = "M6 10a6 6 0 0 1 12 0c0 4.5 1.5 6 2 6.5H4c.5-.5 2-2 2-6.5Z"
private const val BELL_CLAPPER = "M10 19.5a2.2 2.2 0 0 0 4 0"
private const val BELL_SLASH = "M4 4l16 16"

@Composable
fun SkyArt(sun: Boolean) {
    if (sun) Emblem(SUN, RAYS) else Emblem(MOON, SPARK)
}

@Composable
fun BellArt(on: Boolean) {
    Emblem(BELL_BODY, if (on) BELL_CLAPPER else BELL_CLAPPER + BELL_SLASH, on)
}

@Composable
private fun Emblem(body: String, detail: String, lit: Boolean = true) {
    val colors = Theme.colors
    val shape = remember(body) { PathParser().parsePathString(body).toPath() }
    val lines = remember(detail) { PathParser().parsePathString(detail).toPath() }
    val ink = if (lit) colors.accentBright else colors.textMuted
    val base = if (lit) colors.accent else colors.textMuted
    Canvas(Modifier.fillMaxSize()) {
        val side = 58.dp.toPx()
        val corner = CornerRadius(18.dp.toPx())
        val at = Offset(center.x - side / 2f, center.y - side / 2f)
        val fill = Brush.verticalGradient(listOf(base.copy(alpha = 0.24f), base.copy(alpha = 0.08f)), at.y, at.y + side)
        drawRoundRect(fill, at, Size(side, side), corner)
        drawRoundRect(base.copy(alpha = 0.34f), at, Size(side, side), corner, style = Stroke(1.dp.toPx()))
        val unit = 30.dp.toPx() / 24f
        translate(center.x - 12f * unit, center.y - 12f * unit) {
            scale(unit, unit, Offset.Zero) {
                val pen = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(shape, ink.copy(alpha = 0.22f))
                drawPath(shape, ink, style = pen)
                drawPath(lines, ink, style = pen)
            }
        }
    }
}
