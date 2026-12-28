package com.zerox00.browser.sound

import com.zerox00.browser.LocalSheetClose
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.BottomSheet
import com.zerox00.browser.ConfirmDelete
import com.zerox00.browser.OverlaySlot
import com.zerox00.browser.R

@Composable
fun SoundSheets(ui: SoundsUi) {
    val entry = ui.state.items.firstOrNull { it.id == ui.editing } ?: return
    val draft = remember(entry.id, entry.durationMs) { SoundDraft(entry) }
    val deleting = ui.deleting == entry.id
    OverlaySlot {
        BottomSheet(onDismiss = if (deleting) ui::cancelDelete else ui::closeSheets) {
            if (deleting) DeleteSheet(ui, entry) else EditSheet(ui, entry, draft)
        }
    }
}

@Composable
private fun ColumnScope.EditSheet(ui: SoundsUi, entry: SoundEntry, draft: SoundDraft) {
    val path = ui.state.path(entry.id)
    val actions = SoundEditActions(
        onGain = { ui.preview.setGain(entry.id, it) },
        onTrim = { start, end -> ui.preview.restart(entry.id, path, start, end, draft.gain) },
        onPreview = { ui.preview.toggle(entry.id, path, draft.range.first, draft.range.second, draft.gain) },
        onDelete = { ui.deleting = entry.id },
        onSave = { ui.save(entry.id, draft) },
        onCancel = ui::closeSheets,
    )
    val playing = ui.preview.playingId == entry.id
    val cursor = if (playing) ui.preview.positionMs else null
    SoundEditSheet(entry, draft, ui.state.waves[entry.id], cursor, actions)
}

@Composable
private fun ColumnScope.DeleteSheet(ui: SoundsUi, entry: SoundEntry) {
    val next = SoundOps.successor(ui.state.items, ui.state.activeId, entry.id)
    val subtitle = when {
        next != null -> stringResource(R.string.sounds_delete_moves, next.name)
        entry.id == ui.state.activeId -> stringResource(R.string.sounds_delete_empty)
        else -> stringResource(R.string.sounds_delete_keeps)
    }
    val close = LocalSheetClose.current
    ConfirmDelete(
        title = stringResource(R.string.sounds_delete_title),
        subtitle = subtitle,
        onCancel = { close(ui::cancelDelete) },
        onConfirm = { close { ui.confirmDelete(entry.id) } },
    )
}
