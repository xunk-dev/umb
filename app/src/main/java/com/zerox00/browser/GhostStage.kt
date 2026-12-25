package com.zerox00.browser

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.DeviceArt
import com.zerox00.browser.designsystem.components.Mascot
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostProfile

private const val OFF_ALPHA = 0.35f

@Composable
internal fun GhostStage(profile: GhostProfile) {
    val colors = Theme.colors
    val seen = if (profile.on) colors.accentBright else colors.textMuted
    Row(
        Modifier.fillMaxWidth().height(200.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StageSide(stringResource(R.string.ghost_stage_phone), colors.textMuted) { RealPhone(colors.textMuted) }
        GhostHalo(profile.on)
        StageSide(stringResource(R.string.ghost_stage_seen), seen) {
            DeviceArt(artForProfile(profile), seen, width = 68.dp, animate = profile.on)
        }
    }
}

@Composable
private fun StageSide(label: String, tint: Color, art: @Composable () -> Unit) {
    Column(
        Modifier.width(72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        art()
        AppText(label, style = AppType.caption, color = tint, maxLines = 2, align = TextAlign.Center)
    }
}

@Composable
private fun GhostHalo(on: Boolean) {
    val accent = Theme.colors.accent
    Box(Modifier.size(172.dp), contentAlignment = Alignment.Center) {
        if (on) Canvas(Modifier.size(172.dp)) { drawHalo(accent) }
        Mascot(Modifier.size(148.dp).alpha(if (on) 1f else OFF_ALPHA))
    }
}

private fun DrawScope.drawHalo(accent: Color) {
    val r = size.minDimension / 2f
    drawCircle(accent.copy(alpha = 0.18f), r - 1.dp.toPx(), style = Stroke(1.dp.toPx()))
    drawCircle(accent.copy(alpha = 0.14f), r * 0.77f)
    drawCircle(accent.copy(alpha = 0.14f), r * 0.56f)
}

@Composable
private fun RealPhone(tint: Color) {
    Canvas(Modifier.size(36.dp, 60.dp)) {
        val line = 1.5.dp.toPx()
        val dashes = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(
            tint, Offset(line, line), Size(size.width - line * 2, size.height - line * 2),
            CornerRadius(8.dp.toPx()), Stroke(line, pathEffect = dashes),
        )
        drawCircle(tint, 5.dp.toPx(), Offset(size.width / 2f, size.height * 0.43f), style = Stroke(line))
        drawLine(tint, Offset(size.width * 0.3f, size.height * 0.68f), Offset(size.width * 0.7f, size.height * 0.68f), line, StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.38f, size.height * 0.12f), Offset(size.width * 0.62f, size.height * 0.12f), line, StrokeCap.Round)
    }
}
