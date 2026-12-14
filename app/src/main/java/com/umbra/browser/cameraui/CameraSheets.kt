package com.umbra.browser.cameraui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.umbra.browser.BottomSheet
import com.umbra.browser.ConfirmDelete
import com.umbra.browser.OverlaySlot
import com.umbra.browser.R
import androidx.compose.ui.unit.dp
import com.umbra.browser.camera.CameraKind

@Composable
fun CameraSheets(ui: CameraUi) {
    val item = ui.state.entries.firstOrNull { it.id == ui.deleting } ?: return
    val title = if (item.kind == CameraKind.VIDEO) R.string.camera_delete_video else R.string.camera_delete_image
    OverlaySlot {
        BottomSheet(onDismiss = { ui.deleting = null }) {
            ConfirmDelete(
                title = stringResource(title),
                subtitle = stringResource(R.string.camera_delete_keeps),
                onCancel = { ui.deleting = null },
                onConfirm = { ui.confirmDelete(item.id) },
                leading = { CameraThumb(ui.state, item, true, size = 64.dp) },
            )
        }
    }
}
