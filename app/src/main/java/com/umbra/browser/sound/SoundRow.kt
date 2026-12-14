package com.umbra.browser.sound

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
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GlassCard
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Palette
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.press

@Composable
fun SoundRow(entry: SoundEntry, active: Boolean, onUse: () -> Unit, onEdit: () -> Unit) {
    val colors = Theme.colors
    val edit = stringResource(R.string.sounds_edit)
    GlassCard(
        Modifier.fillMaxWidth().press(if (active) onEdit else onUse, onEdit, edit),
        active = active,
        shape = AppShape.Bar,
    ) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 66.dp).padding(start = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier.weight(1f).padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                AppText(entry.name, style = AppType.heading, maxLines = 1)
                AppText(rowInfo(entry), style = AppType.small, color = colors.textMuted, maxLines = 1)
            }
            Box(Modifier.width(76.dp), contentAlignment = Alignment.Center) {
                if (active) InUseDot() else AppText(stringResource(R.string.sounds_use), style = AppType.label, color = colors.textSecondary, maxLines = 1)
            }
        }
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
