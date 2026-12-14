package com.umbra.browser

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.HubButton
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppSpace
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.floating.FloatSettingsCard
import com.umbra.browser.floating.FloatState

@Composable
fun SettingsSheet(page: SettingsPage, float: FloatState, onClose: () -> Unit) {
    BottomSheet(onClose, AppSpace.Margin) {
        AppText(stringResource(page.title), Modifier.fillMaxWidth(), AppType.title)
        when (page) {
            SettingsPage.THEME -> {
                ThemeCard()
                HubButton(stringResource(R.string.common_done), onClose, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
            }
            SettingsPage.FLOAT -> FloatSettingsCard(float, onClose)
            SettingsPage.SPEED -> PerfCard()
            SettingsPage.DATA -> {
                BackupCard()
                SessionCard()
            }
            else -> Unit
        }
    }
}
