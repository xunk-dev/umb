package com.zerox00.browser.cameraui

import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.components.AppText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.zerox00.browser.LocalSheetClose
import com.zerox00.browser.camera.CameraEntry
import com.zerox00.browser.designsystem.components.PillButton
import com.zerox00.browser.designsystem.components.PillStyle
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.sound.NameField
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.BottomSheet
import com.zerox00.browser.ConfirmDelete
import com.zerox00.browser.OverlaySlot
import com.zerox00.browser.R
import androidx.compose.ui.unit.dp
import com.zerox00.browser.camera.CameraKind

@Composable
fun CameraSheets(ui: CameraUi) {
    if (ui.about) AboutSheet { ui.about = false }
    val id = ui.deleting ?: ui.editing ?: return
    val item = ui.state.entries.firstOrNull { it.id == id } ?: return
    var name by remember(item.id) { mutableStateOf(item.name) }
    val deleting = ui.deleting == item.id
    val dismiss: () -> Unit = {
        if (deleting) {
            ui.deleting = null
        } else {
            ui.editing = null
        }
    }
    OverlaySlot {
        BottomSheet(onDismiss = dismiss) {
            if (deleting) DeleteSource(ui, item) else EditSource(ui, item, name) { name = it }
        }
    }
}

@Composable
private fun ColumnScope.DeleteSource(ui: CameraUi, item: CameraEntry) {
    val title = if (item.kind == CameraKind.VIDEO) R.string.camera_delete_video else R.string.camera_delete_image
    val close = LocalSheetClose.current
    ConfirmDelete(
        title = stringResource(title),
        subtitle = stringResource(R.string.camera_delete_keeps),
        onCancel = { close { ui.deleting = null } },
        onConfirm = { close { ui.confirmDelete(item.id) } },
        leading = { CameraThumb(ui.state, item, true, size = 64.dp) },
    )
}

@Composable
private fun ColumnScope.EditSource(ui: CameraUi, item: CameraEntry, name: String, onName: (String) -> Unit) {
    val close = LocalSheetClose.current
    CameraThumb(ui.state, item, true, size = 64.dp)
    NameField(name, onName)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton(stringResource(R.string.camera_move_back), { ui.state.move(item.id, -1) }, Modifier.weight(1f))
        PillButton(stringResource(R.string.camera_move_on), { ui.state.move(item.id, 1) }, Modifier.weight(1f))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton(stringResource(R.string.sounds_save), { close { ui.rename(item.id, name) } }, Modifier.weight(1f), PillStyle.Light)
        PillButton(stringResource(R.string.editor_cancel), { close { ui.editing = null } }, Modifier.weight(1f))
    }
    PillButton(stringResource(R.string.media_delete_action), { ui.deleting = item.id }, Modifier.fillMaxWidth(), PillStyle.Ember, AppIcon.TRASH)
}

@Composable
private fun AboutSheet(onDismiss: () -> Unit) {
    OverlaySlot {
        BottomSheet(onDismiss = onDismiss) {
            AppText(stringResource(R.string.camera_preview_title), style = AppType.title)
            AppText(stringResource(R.string.camera_preview_hint), color = Theme.colors.textSecondary)
            AppText(stringResource(R.string.camera_toggle_hint), color = Theme.colors.textSecondary)
        }
    }
}
