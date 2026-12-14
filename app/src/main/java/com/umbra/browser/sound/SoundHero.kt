package com.umbra.browser.sound

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.PillButton
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.press

private val HeroTime = AppType.heading.copy(fontSize = 38.sp, lineHeight = 44.sp, fontWeight = FontWeight.SemiBold)

@Composable
fun SoundHero(ui: SoundsUi, modifier: Modifier = Modifier) {
    val entry = ui.active
    Column(
        modifier.fillMaxWidth().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(32.dp),
    ) {
        HeroWave(ui, entry)
        HeroRow(ui, entry)
    }
}

@Composable
private fun HeroWave(ui: SoundsUi, entry: SoundEntry?) {
    val frame = Modifier.fillMaxWidth().height(120.dp)
    if (entry == null) {
        val ticks = remember { WavePeaks.ticks() }
        WaveView(ticks, 0f, 1f, frame, lit = Theme.colors.textMuted.copy(alpha = 0.4f))
        return
    }
    val peaks = ui.state.waves[entry.id] ?: remember { WavePeaks.flat() }
    val total = entry.durationMs.coerceAtLeast(1L).toFloat()
    val edit = stringResource(R.string.sounds_edit)
    WaveView(
        peaks = peaks,
        from = entry.rangeStartMs / total,
        to = entry.rangeEndMs / total,
        modifier = frame.semantics { contentDescription = edit }.press({ ui.editing = entry.id }),
        handles = true,
    )
}

@Composable
private fun HeroRow(ui: SoundsUi, entry: SoundEntry?) {
    val colors = Theme.colors
    val label = if (entry == null) R.string.mic_empty else R.string.mic_ready
    val time = if (entry == null) colors.textMuted.copy(alpha = 0.55f) else colors.textPrimary
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(horizontalAlignment = Alignment.Start) {
            AppText(stringResource(label), style = AppType.label, color = colors.textSecondary, maxLines = 1)
            AppText(SoundOps.durationLabel(entry?.playMs ?: 0L), style = HeroTime, color = time, maxLines = 1)
        }
        HeroAction(ui, entry)
    }
}

@Composable
private fun HeroAction(ui: SoundsUi, entry: SoundEntry?) {
    if (entry == null) {
        val text = if (ui.busy) R.string.sounds_importing else R.string.sounds_choose
        PillButton(stringResource(text), ui::add, icon = AppIcon.ADD)
        return
    }
    val playing = ui.preview.playingId == entry.id
    val text = if (playing) R.string.sounds_preview_stop else R.string.sounds_preview
    PillButton(stringResource(text), { ui.togglePreview(entry) }, icon = if (playing) AppIcon.STOP else AppIcon.PLAY)
}
