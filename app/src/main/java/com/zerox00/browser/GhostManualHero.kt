package com.zerox00.browser

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.DeviceArt
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostFix
import com.zerox00.browser.ghost.GhostProfile

@Composable
internal fun ManualHero(profile: GhostProfile, onFix: () -> Unit) {
    val colors = Theme.colors
    val score = GhostFix.score(profile)
    val good = score == GhostFix.CHECKS
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScoreRing(profile, score)
        val title = if (good) R.string.ghost_score_good else R.string.ghost_score_bad
        AppText(stringResource(title), style = AppType.heading.copy(fontWeight = FontWeight.SemiBold), maxLines = 2)
        AppText(
            stringResource(R.string.ghost_score_value, score, GhostFix.CHECKS),
            style = AppType.caption, color = colors.textMuted,
        )
        if (!good) HubButton(stringResource(R.string.ghost_fix), onFix)
    }
}

@Composable
private fun ScoreRing(profile: GhostProfile, score: Int) {
    val track = Theme.colors.cardBorder
    val ink = Theme.colors.accentBright
    Box(Modifier.size(148.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(148.dp)) {
            val width = 8.dp.toPx()
            val corner = Offset(width / 2, width / 2)
            val area = Size(size.width - width, size.height - width)
            val stroke = Stroke(width, cap = StrokeCap.Round)
            drawArc(track, 0f, 360f, false, corner, area, style = stroke)
            drawArc(ink, -90f, 360f * score / GhostFix.CHECKS, false, corner, area, style = stroke)
        }
        DeviceArt(artForProfile(profile), ink, width = 72.dp, animate = false)
    }
}
