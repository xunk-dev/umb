package com.zerox00.browser

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.designsystem.theme.Theme

private const val ART_WIDTH = 350f
private const val ART_HEIGHT = 230f
private const val MASK =
    "M0 -52C34 -52 46 -24 46 8c0 22 -8 36 -8 36H-38s-8 -14 -8 -36c0 -32 12 -60 46 -60z"

@Composable
internal fun IdentityHero() {
    val colors = Theme.colors
    val mask = remember { PathParser().parsePathString(MASK).toPath() }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(AppShape.Hub)
            .background(Brush.radialGradient(listOf(lerp(colors.card, colors.accent, 0.18f), colors.card)))
            .border(1.dp, colors.cardBorder, AppShape.Hub)
            .padding(bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.fillMaxWidth().height(210.dp)) { drawIdentityArt(mask) }
        AppText(stringResource(R.string.ghost_identity_current), style = AppType.heading)
        AppText(stringResource(R.string.ghost_identity_saved), style = AppType.small, color = colors.textMuted, maxLines = 2)
    }
}

private fun DrawScope.drawIdentityArt(mask: Path) {
    val fit = minOf(size.width / ART_WIDTH, size.height / ART_HEIGHT)
    translate((size.width - ART_WIDTH * fit) / 2f, (size.height - ART_HEIGHT * fit) / 2f) {
        scale(fit, fit, Offset.Zero) {
            val pivot = Offset(175f, 115f)
            rotate(-9f, pivot) {
                drawRoundRect(Palette.Smoke, Offset(62f, 45f), Size(220f, 140f), CornerRadius(18f), alpha = 0.6f)
            }
            rotate(4f, pivot) { drawCardFront(mask) }
        }
    }
}

private fun DrawScope.drawCardFront(mask: Path) {
    drawRoundRect(Palette.CrimsonDeep, Offset(55f, 42f), Size(240f, 150f), CornerRadius(20f))
    translate(112f, 120f) {
        scale(0.85f, 0.85f, Offset.Zero) { drawMask(mask) }
    }
    listOf(Triple(76f, 100f, 0.9f), Triple(98f, 70f, 0.45f), Triple(116f, 86f, 0.45f)).forEach { (y, width, alpha) ->
        drawRoundRect(Palette.Snow, Offset(170f, y), Size(width, 9f), CornerRadius(4f), alpha = alpha)
    }
    drawFingerArcs()
}

private fun DrawScope.drawMask(mask: Path) {
    drawPath(mask, Palette.MarkHood)
    drawPath(mask, Palette.Ember, style = Stroke(2f))
    drawOval(Palette.MarkFace, Offset(-26f, -24f), Size(52f, 60f))
    drawLine(Palette.Ember, Offset(-18f, 2f), Offset(-5f, 6f), 5f, StrokeCap.Round)
    drawLine(Palette.Ember, Offset(18f, 2f), Offset(5f, 6f), 5f, StrokeCap.Round)
}

private fun DrawScope.drawFingerArcs() {
    listOf(7f, 14f, 21f).forEachIndexed { index, r ->
        val arc = Path().apply {
            moveTo(250f - r, 166f + r * 0.5f)
            lineTo(250f - r, 166f)
            arcTo(Rect(250f - r, 166f - r, 250f + r, 166f + r), 180f, 180f, false)
            lineTo(250f + r, 166f + r * (0.2f + 0.12f * index))
        }
        drawPath(arc, Palette.IrisPale, alpha = 1f - index * 0.1f, style = Stroke(3f, cap = StrokeCap.Round))
    }
}
