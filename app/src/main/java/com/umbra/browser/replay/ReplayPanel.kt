package com.umbra.browser.replay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GlassButton
import com.umbra.browser.designsystem.components.SectionTitle
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.components.GlassCard
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme

@Composable
internal fun ReplayPanel(wire: ReplayWire, onClose: () -> Unit, onEdit: (String) -> Unit) {
    GlassCard(Modifier.padding(top = 56.dp, start = 8.dp, end = 8.dp).fillMaxWidth().background(Theme.colors.background, AppShape.Tile)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(AppIcon.REPLAY, stringResource(R.string.replay_title))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(stringResource(R.string.replay_record), {
                    onClose()
                    wire.record(MacroKind.UI)
                }, primary = true, icon = AppIcon.RECORD)
                GlassButton(stringResource(R.string.replay_record_requests), {
                    onClose()
                    wire.record(MacroKind.REQUESTS)
                }, primary = true, icon = AppIcon.RECORD)
            }
            GlassButton(stringResource(R.string.replay_record_ws), {
                onClose()
                wire.record(MacroKind.REQUESTS, true)
            }, icon = AppIcon.RECORD)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(stringResource(R.string.replay_import), { wire.import() }, icon = AppIcon.IMPORT)
                GlassButton(stringResource(R.string.replay_export), { wire.export() }, icon = AppIcon.EXPORT)
                GlassButton(stringResource(R.string.replay_export_bodies), { wire.askBodies() }, icon = AppIcon.EXPORT)
            }
            wire.notice?.let { AppText(stringResource(it.res, it.a, it.b), style = AppType.caption, color = Theme.colors.accentBright, maxLines = 3) }
            if (wire.macros.isEmpty()) {
                AppText(stringResource(R.string.replay_none), style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 4)
            }
            LazyColumn(Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(wire.macros, key = { it.id }) { MacroRow(it, wire, onClose, onEdit) }
            }
            GlassButton(stringResource(R.string.replay_close), onClose, icon = AppIcon.CROSS)
        }
    }
}

@Composable
private fun MacroRow(macro: Macro, wire: ReplayWire, onClose: () -> Unit, onEdit: (String) -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppText(macro.name, style = AppType.label, maxLines = 1)
            AppText(modeLine(macro), style = AppType.caption, color = Theme.colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassButton(stringResource(R.string.replay_play), {
                    onClose()
                    wire.play(macro.id)
                }, primary = true, icon = AppIcon.PLAY)
                GlassButton(stringResource(R.string.replay_edit), { onEdit(macro.id) }, icon = AppIcon.EDIT, iconOnly = true)
                GlassButton(stringResource(R.string.replay_delete), { wire.delete(macro.id) }, icon = AppIcon.TRASH, iconOnly = true)
            }
        }
    }
}

@Composable
private fun modeLine(macro: Macro): String {
    val count = if (macro.kind == MacroKind.REQUESTS) {
        stringResource(R.string.replay_reqs_count, macro.reqCount)
    } else {
        stringResource(R.string.replay_steps, macro.steps.size)
    }
    val mode = stringResource(if (macro.kind == MacroKind.REQUESTS) R.string.replay_mode_requests else R.string.replay_mode_ui)
    return mode + " - " + count
}
