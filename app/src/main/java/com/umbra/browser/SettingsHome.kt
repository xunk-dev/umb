package com.umbra.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.ArtTile
import com.umbra.browser.designsystem.components.BellArt
import com.umbra.browser.designsystem.components.GroupLabel
import com.umbra.browser.designsystem.components.HubCard
import com.umbra.browser.designsystem.components.HubChevron
import com.umbra.browser.designsystem.components.HubRow
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.components.Mascot
import com.umbra.browser.designsystem.components.MicWavesArt
import com.umbra.browser.designsystem.components.SkyArt
import com.umbra.browser.designsystem.components.StatusCell
import com.umbra.browser.designsystem.components.StatusSegments
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppSpace
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.designsystem.theme.ThemeMode
import com.umbra.browser.web.Notifier

@Composable
fun SettingsHome(floatSize: Int, open: (SettingsPage) -> Unit) {
    val context = LocalContext.current
    val security = remember { SecurityState.read(context.applicationContext) }
    val notifyOn = remember { Notifier.enabled(context.applicationContext) }
    Persona(security)
    SecurityHub(security) { open(SettingsPage.SECURITY) }
    GroupLabel(stringResource(R.string.settings_group_custom))
    CustomTiles(floatSize, notifyOn, open)
    GroupLabel(stringResource(R.string.settings_group_tools))
    HubRows {
        HubRow(AppIcon.SEARCH, stringResource(R.string.proxycheck_title), onClick = { open(SettingsPage.CHECKER) })
        HubRow(AppIcon.GAUGE, stringResource(R.string.settings_speed_title), onClick = { open(SettingsPage.SPEED) })
        HubRow(AppIcon.DOWNLOAD, stringResource(R.string.downloads_title), onClick = { open(SettingsPage.DOWNLOADS) })
        HubRow(AppIcon.ARCHIVE, stringResource(R.string.settings_data_title), value = stringResource(R.string.settings_data_sub), divider = false, onClick = { open(SettingsPage.DATA) })
    }
}

@Composable
private fun CustomTiles(floatSize: Int, notifyOn: Boolean, open: (SettingsPage) -> Unit) {
    val mode = ThemeChoice.mode
    val sun = mode == ThemeMode.LIGHT || (mode == ThemeMode.SYSTEM && !isSystemInDarkTheme())
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ArtTile(stringResource(R.string.theme_title), stringResource(themeLabel(mode)), Modifier.weight(1f), { open(SettingsPage.THEME) }) { SkyArt(sun) }
        ArtTile(stringResource(R.string.settings_float_title), localDigits(floatSize.toString(), arabicUi()), Modifier.weight(1f), { open(SettingsPage.FLOAT) }) { MicWavesArt() }
        ArtTile(stringResource(R.string.notify_title), stringResource(if (notifyOn) R.string.state_on else R.string.state_off), Modifier.weight(1f), { open(SettingsPage.NOTIFY) }) { BellArt(notifyOn) }
    }
}

private fun themeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.DARK -> R.string.theme_dark
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.SYSTEM -> R.string.theme_system
}

@Composable
private fun Persona(state: SecurityState) {
    val status = when {
        state.active == state.total -> R.string.settings_status_all
        state.active == 0 -> R.string.settings_status_none
        else -> R.string.settings_status_part
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
        Column(Modifier.weight(1f)) {
            AppText(stringResource(R.string.settings_title), style = AppType.hero, maxLines = 1)
            AppText(stringResource(status), style = AppType.label, color = Theme.colors.accentBright, maxLines = 2)
        }
        Mascot(Modifier.size(88.dp))
    }
}

@Composable
private fun SecurityHub(state: SecurityState, onClick: () -> Unit) {
    val tap = Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
    HubCard(tap) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppText(stringResource(R.string.sec_title), Modifier.weight(1f), AppType.badge, maxLines = 1)
            AppText(stringResource(R.string.sec_count, state.active, state.total), style = AppType.label, color = Theme.colors.accentBright, maxLines = 1)
            HubChevron()
        }
        StatusSegments(state.total, state.active)
        state.cells.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { cell -> StatusCell(cell.icon, stringResource(cell.title), cell.stateText(), cell.on, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SecurityCell.stateText(): String = detail ?: stringResource(if (on) R.string.state_on else if (offAction) R.string.state_enable else R.string.state_off)
