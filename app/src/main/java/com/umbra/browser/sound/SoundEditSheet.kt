package com.umbra.browser.sound

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GlassCard
import com.umbra.browser.designsystem.components.PillButton
import com.umbra.browser.designsystem.components.PillStyle
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.designsystem.theme.pinned
import com.umbra.browser.press

class SoundEditActions(
    val onRename: (String) -> Unit,
    val onGain: (Int) -> Unit,
    val onTrim: (Long, Long) -> Unit,
    val onPreview: (Long, Long) -> Unit,
    val onDelete: () -> Unit,
    val onDone: () -> Unit,
)

@Composable
fun ColumnScope.SoundEditSheet(entry: SoundEntry, peaks: FloatArray?, previewing: Boolean, actions: SoundEditActions) {
    var name by remember(entry.id) { mutableStateOf(entry.name) }
    var range by remember(entry.id, entry.rangeStartMs, entry.rangeEndMs) {
        mutableStateOf(entry.rangeStartMs to entry.rangeEndMs)
    }
    NameField(name) {
        name = it
        actions.onRename(it)
    }
    WaveSection(entry, peaks ?: remember { WavePeaks.flat() }, range, { range = it }, actions.onTrim)
    VolumeSection(entry.gain, actions.onGain)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val label = if (previewing) R.string.sounds_preview_stop else R.string.sounds_preview
        PillButton(
            stringResource(label),
            { actions.onPreview(range.first, range.second) },
            Modifier.weight(1f),
            icon = if (previewing) AppIcon.STOP else AppIcon.PLAY,
        )
        PillButton(stringResource(R.string.sounds_done), actions.onDone, Modifier.weight(1f), PillStyle.Light)
    }
    DeleteLink(actions.onDelete)
}

@Composable
private fun NameField(value: String, onChange: (String) -> Unit) {
    val colors = Theme.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val direction = if (rtl) TextDirection.Rtl else TextDirection.Ltr
    GlassCard(Modifier.fillMaxWidth(), active = true, shape = AppShape.Bar) {
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.weight(1f).padding(vertical = 18.dp),
                textStyle = AppType.heading.copy(color = colors.textPrimary, textDirection = direction).pinned(),
                singleLine = true,
                cursorBrush = SolidColor(colors.accentBright),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) AppText(stringResource(R.string.editor_name), color = colors.textMuted)
                        inner()
                    }
                },
            )
            AppIconView(AppIcon.EDIT, colors.textSecondary, size = 20.dp)
        }
    }
}

@Composable
private fun WaveSection(
    entry: SoundEntry,
    peaks: FloatArray,
    range: Pair<Long, Long>,
    onRange: (Pair<Long, Long>) -> Unit,
    onTrim: (Long, Long) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (entry.canTrim) {
            TrimBar(entry.durationMs, range.first, range.second, peaks, { start, end -> onRange(start to end) }, onTrim)
        } else {
            WaveView(peaks, 0f, 1f, Modifier.fillMaxWidth().height(96.dp))
        }
        TimesRow(range.first, range.second)
    }
}

@Composable
private fun TimesRow(startMs: Long, endMs: Long) {
    val colors = Theme.colors
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                AppText(SoundOps.durationLabel(startMs), style = AppType.small, color = colors.textMuted)
            }
            AppText(SoundOps.durationLabel(endMs - startMs), style = AppType.rowTitle, color = colors.textPrimary)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                AppText(SoundOps.durationLabel(endMs), style = AppType.small, color = colors.textMuted)
            }
        }
    }
}

@Composable
private fun VolumeSection(gain: Int, onGain: (Int) -> Unit) {
    val colors = Theme.colors
    var level by remember(gain) { mutableIntStateOf(gain) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AppText(stringResource(R.string.sounds_volume), style = AppType.label, color = colors.textSecondary)
            AppText("$level%", style = AppType.label, color = colors.textSecondary)
        }
        VolumeSlider(level, { level = it }, onGain)
    }
}

@Composable
private fun DeleteLink(onDelete: () -> Unit) {
    val ember = Theme.colors.accentBright
    Row(
        Modifier.height(44.dp).press(onDelete),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(stringResource(R.string.sounds_delete), style = AppType.rowTitle.copy(fontSize = 15.sp), color = ember)
        AppIconView(AppIcon.TRASH, ember, size = 20.dp)
    }
}
