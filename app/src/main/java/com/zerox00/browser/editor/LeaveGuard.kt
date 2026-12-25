package com.zerox00.browser.editor

import com.zerox00.browser.CapsuleConfirm
import com.zerox00.browser.CapsuleIcon
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.R

@Composable
internal fun rememberLeaveGuard(draft: SiteDraft, initial: SiteDraft, onClose: () -> Unit): () -> Unit {
    var asking by remember { mutableStateOf(false) }
    val leave = { if (draft == initial) onClose() else asking = true }
    if (asking) {
        CapsuleConfirm(
            CapsuleIcon.PEN, stringResource(R.string.leave_title), stringResource(R.string.capsule_no_undo),
            stringResource(R.string.leave_yes),
            onYes = {
                asking = false
                onClose()
            },
            onNo = { asking = false },
        )
    }
    BackHandler(onBack = leave)
    return leave
}
