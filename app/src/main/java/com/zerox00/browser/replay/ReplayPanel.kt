package com.zerox00.browser.replay

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.components.SegmentedControl
import com.zerox00.browser.BottomSheet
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
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.components.SectionTitle
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.components.GlassCard
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
internal fun ReplayPanel(wire: ReplayWire, onClose: () -> Unit, onEdit: (String) -> Unit) {
    var kind by remember { mutableIntStateOf(0) }
    BottomSheet(onClose) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppText(stringResource(R.string.replay_title), Modifier.weight(1f), AppType.title)
            GlassButton(stringResource(R.string.replay_close), onClose, icon = AppIcon.CROSS, iconOnly = true)
        }
        SegmentedControl(
            listOf(stringResource(R.string.replay_kind_clicks), stringResource(R.string.replay_kind_requests), "+ WebSocket"),
            kind,
            { kind = it },
            stretch = true,
        )
        ReplayTools(wire)
        wire.notice?.let { AppText(stringResource(it.res, it.a, it.b), style = AppType.caption, color = Theme.colors.accentBright, maxLines = 3) }
        if (wire.macros.isEmpty()) {
            AppText(stringResource(R.string.replay_none), style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 4)
        }
        LazyColumn(Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(wire.macros, key = { it.id }) { MacroRow(it, wire, onClose, onEdit) }
        }
        GlassButton(stringResource(R.string.replay_start), {
            onClose()
            wire.record(if (kind == 0) MacroKind.UI else MacroKind.REQUESTS, kind == 2)
        }, Modifier.fillMaxWidth(), primary = true, icon = AppIcon.RECORD)
    }
}

@Composable
private fun ReplayTools(wire: ReplayWire) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tool(AppIcon.IMPORT, stringResource(R.string.replay_import), Modifier.weight(1f)) { wire.import() }
        Tool(AppIcon.EXPORT, stringResource(R.string.replay_export), Modifier.weight(1f)) { wire.export() }
        Tool(AppIcon.ARCHIVE, stringResource(R.string.replay_export_bodies), Modifier.weight(1f)) { wire.askBodies() }
    }
}

@Composable
private fun Tool(icon: AppIcon, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(AppShape.Tile).background(Theme.colors.card).clickable(onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AppIconView(icon, Theme.colors.accentBright, size = 20.dp)
        AppText(label, style = AppType.caption, align = TextAlign.Center, maxLines = 2)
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
