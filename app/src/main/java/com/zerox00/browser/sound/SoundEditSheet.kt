package com.zerox00.browser.sound

import com.zerox00.browser.LocalSheetClose
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.fieldDirection
import com.zerox00.browser.designsystem.components.fieldKeyboard
import com.zerox00.browser.designsystem.components.GlassCard
import com.zerox00.browser.designsystem.components.PillButton
import com.zerox00.browser.designsystem.components.PillStyle
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.designsystem.theme.pinned
import com.zerox00.browser.press

class SoundEditActions(
    val onGain: (Int) -> Unit,
    val onTrim: (Long, Long) -> Unit,
    val onPreview: () -> Unit,
    val onDelete: () -> Unit,
    val onSave: () -> Unit,
    val onCancel: () -> Unit,
)

@Composable
fun ColumnScope.SoundEditSheet(
    entry: SoundEntry,
    draft: SoundDraft,
    peaks: FloatArray?,
    cursorMs: Long?,
    actions: SoundEditActions,
) {
    NameField(draft.name) { draft.name = it }
    if (!draft.valid) {
        AppText(stringResource(R.string.sounds_name_required), Modifier.fillMaxWidth(), AppType.small, Theme.colors.accentBright)
    }
    WaveSection(entry, peaks ?: remember { WavePeaks.flat() }, draft, cursorMs, actions.onTrim)
    VolumeSection(draft.gain) {
        draft.gain = it
        actions.onGain(it)
    }
    PreviewButton(cursorMs != null, actions.onPreview)
    val close = LocalSheetClose.current
    SaveRow(draft.valid, { if (draft.valid) close(actions.onSave) }, { close(actions.onCancel) })
    DeleteLink(actions.onDelete)
}

@Composable
private fun PreviewButton(playing: Boolean, onClick: () -> Unit) {
    val label = if (playing) R.string.sounds_preview_stop else R.string.sounds_preview
    val icon = if (playing) AppIcon.STOP else AppIcon.PLAY
    PillButton(stringResource(label), onClick, Modifier.fillMaxWidth(), icon = icon)
}

@Composable
private fun SaveRow(valid: Boolean, onSave: () -> Unit, onCancel: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val save = Modifier.weight(1f).alpha(if (valid) 1f else 0.4f).semantics { if (!valid) disabled() }
        PillButton(stringResource(R.string.sounds_save), onSave, save, PillStyle.Light)
        PillButton(stringResource(R.string.editor_cancel), onCancel, Modifier.weight(1f))
    }
}

@Composable
internal fun NameField(value: String, onChange: (String) -> Unit) {
    val colors = Theme.colors
    val direction = fieldDirection(false)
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
                keyboardOptions = fieldKeyboard(KeyboardType.Text, false),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            AppText(stringResource(R.string.editor_name), Modifier.fillMaxWidth(), AppType.heading.copy(textDirection = direction), colors.textMuted, maxLines = 1)
                        }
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
    draft: SoundDraft,
    cursorMs: Long?,
    onTrim: (Long, Long) -> Unit,
) {
    val (start, end) = draft.range
    val cursor = cursorMs?.let { it.toFloat() / entry.durationMs.coerceAtLeast(1L) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (entry.canTrim) {
            TrimBar(entry.durationMs, start, end, peaks, { first, last -> draft.range = first to last }, onTrim, cursor = cursor)
            TrimSteps(entry.durationMs, draft, onTrim)
        } else {
            WaveView(peaks, 0f, 1f, Modifier.fillMaxWidth().height(96.dp), cursor = cursor)
            TimesRow(start, end)
        }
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
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AppText(stringResource(R.string.sounds_volume), style = AppType.label, color = colors.textSecondary)
            AppText("$gain%", style = AppType.label, color = colors.textSecondary)
        }
        VolumeSlider(gain, onGain, onGain)
        if (gain > 100) {
            AppText(stringResource(R.string.sounds_boost_note), style = AppType.small, color = colors.textMuted)
        }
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
