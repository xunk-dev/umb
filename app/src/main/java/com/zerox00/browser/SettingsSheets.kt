package com.zerox00.browser

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType

@Composable
fun SettingsSheet(page: SettingsPage, onClose: () -> Unit) {
    BottomSheet(onClose, AppSpace.Margin) {
        AppText(stringResource(page.title), Modifier.fillMaxWidth(), AppType.title)
        when (page) {
            SettingsPage.THEME -> {
                ThemeCard()
                HubButton(stringResource(R.string.common_done), onClose, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
            }
            SettingsPage.DATA -> {
                BackupCard()
                SessionCard()
            }
            else -> Unit
        }
    }
}
