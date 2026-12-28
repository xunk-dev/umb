package com.zerox00.browser

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
internal fun LockHelp(onClose: () -> Unit) {
    OverlaySlot {
        BottomSheet(onClose) {
            listOf(R.string.lock_how_ask, R.string.lock_how_forgot, R.string.capture_hint).forEach {
                AppText(stringResource(it), Modifier.fillMaxWidth(), AppType.body, Theme.colors.textSecondary)
            }
            HubButton(stringResource(R.string.lock_understood), onClose, Modifier.fillMaxWidth(), primary = false)
        }
    }
}
