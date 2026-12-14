package com.umbra.browser.sound

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.umbra.browser.BottomSheet
import com.umbra.browser.ConfirmDelete
import com.umbra.browser.OverlaySlot
import com.umbra.browser.R

@Composable
fun SoundSheets(ui: SoundsUi) {
    val entry = ui.state.items.firstOrNull { it.id == ui.editing } ?: return
    val deleting = ui.deleting == entry.id
    OverlaySlot {
        BottomSheet(onDismiss = if (deleting) ui::cancelDelete else ui::closeSheets) {
            if (deleting) DeleteSheet(ui, entry) else EditSheet(ui, entry)
        }
    }
}

@Composable
private fun ColumnScope.EditSheet(ui: SoundsUi, entry: SoundEntry) {
    val state = ui.state
    val actions = SoundEditActions(
        onRename = { state.rename(entry.id, it) },
        onGain = { state.setGain(entry.id, it) },
        onTrim = { start, end -> state.setTrim(entry.id, start, end) },
        onPreview = { start, end -> ui.togglePreview(entry, start, end) },
        onDelete = { ui.deleting = entry.id },
        onDone = ui::closeSheets,
    )
    SoundEditSheet(entry, state.waves[entry.id], ui.preview.playingId == entry.id, actions)
}

@Composable
private fun ColumnScope.DeleteSheet(ui: SoundsUi, entry: SoundEntry) {
    val next = SoundOps.successor(ui.state.items, ui.state.activeId, entry.id)
    val subtitle = when {
        next != null -> stringResource(R.string.sounds_delete_moves, next.name)
        entry.id == ui.state.activeId -> stringResource(R.string.sounds_delete_empty)
        else -> stringResource(R.string.sounds_delete_keeps)
    }
    ConfirmDelete(
        title = stringResource(R.string.sounds_delete_title),
        subtitle = subtitle,
        onCancel = ui::cancelDelete,
        onConfirm = { ui.confirmDelete(entry.id) },
    )
}
