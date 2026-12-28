package com.zerox00.browser.replay

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.BottomSheet
import com.zerox00.browser.ConfirmDelete
import com.zerox00.browser.LocalSheetClose
import com.zerox00.browser.R

@Composable
internal fun MacroDelete(macro: Macro, onDone: () -> Unit, onConfirm: () -> Unit) {
    BottomSheet(onDismiss = onDone) {
        val close = LocalSheetClose.current
        ConfirmDelete(
            title = stringResource(R.string.replay_delete_title, macro.name),
            subtitle = stringResource(R.string.replay_delete_forever),
            onCancel = { close(onDone) },
            onConfirm = {
                close {
                    onConfirm()
                    onDone()
                }
            },
        )
    }
}
