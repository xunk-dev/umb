package com.zerox00.browser.sound

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.activeFlare
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassCard
import com.zerox00.browser.designsystem.components.SwapIcon
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press

@Composable
fun SoundRow(entry: SoundEntry, active: Boolean, playing: Boolean, actions: SoundRowActions) {
    val colors = Theme.colors
    val edit = stringResource(R.string.sounds_edit)
    val preview = stringResource(if (playing) R.string.sounds_preview_stop else R.string.sounds_preview)
    GlassCard(
        Modifier.fillMaxWidth().press(if (active) actions.edit else actions.use, actions.edit, edit).activeFlare(active),
        active = active,
        shape = AppShape.Bar,
    ) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 66.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowButton(if (playing) AppIcon.STOP else AppIcon.PLAY, preview, actions.preview)
            Column(
                Modifier.weight(1f).padding(horizontal = 6.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                AppText(entry.name, style = AppType.heading, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                AppText(rowInfo(entry), style = AppType.small, color = colors.textMuted, maxLines = 1)
            }
            Box(Modifier.width(60.dp), contentAlignment = Alignment.Center) {
                if (active) InUseDot() else AppText(stringResource(R.string.sounds_use), style = AppType.label, color = colors.textSecondary, maxLines = 1)
            }
            RowButton(AppIcon.EDIT, edit, actions.edit)
        }
    }
}

class SoundRowActions(val use: () -> Unit, val preview: () -> Unit, val edit: () -> Unit)

@Composable
private fun RowButton(icon: AppIcon, label: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).semantics { contentDescription = label }.press(onClick), Alignment.Center) {
        SwapIcon(icon, Theme.colors.textSecondary, 20.dp)
    }
}

private fun rowInfo(entry: SoundEntry): String {
    val size = SoundOps.sizeLabel(entry.size)
    return if (entry.durationMs > 0L) size + " · " + SoundOps.durationLabel(entry.playMs) else size
}

@Composable
private fun InUseDot() {
    val description = stringResource(R.string.sounds_in_use)
    Box(
        Modifier.size(10.dp).semantics { contentDescription = description }.drawBehind {
            val reach = size.minDimension / 2f + 10.dp.toPx()
            val glow = Brush.radialGradient(listOf(Palette.EmberDot.copy(alpha = 0.55f), Color.Transparent), center, reach)
            drawCircle(glow, reach)
            drawCircle(Palette.EmberDot, size.minDimension / 2f)
        },
    )
}
