package com.zerox00.browser

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import com.zerox00.browser.designsystem.components.HubToggleRow
import com.zerox00.browser.web.PageTrace
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.ArtTile
import com.zerox00.browser.designsystem.components.BellArt
import com.zerox00.browser.designsystem.components.GroupLabel
import com.zerox00.browser.designsystem.components.HubCard
import com.zerox00.browser.designsystem.components.HubChevron
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.SkyArt
import com.zerox00.browser.designsystem.components.StatusCell
import com.zerox00.browser.designsystem.components.StatusSegments
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.designsystem.theme.ThemeMode
import com.zerox00.browser.web.Notifier

@Composable
fun SettingsHome(open: (SettingsPage) -> Unit) {
    val context = LocalContext.current
    val security = liveSecurityState(context.applicationContext)
    val notifyOn = remember { Notifier.enabled(context.applicationContext) }
    Persona(security)
    SecurityHub(security) { open(SettingsPage.SECURITY) }
    GroupLabel(stringResource(R.string.settings_group_custom))
    CustomTiles(notifyOn, open)
    GroupLabel(stringResource(R.string.record_group))
    HubRows { RecordRows() }
    GroupLabel(stringResource(R.string.settings_group_tools))
    HubRows {
        TraceRow()
        HubRow(AppIcon.SEARCH, stringResource(R.string.proxycheck_title), onClick = { open(SettingsPage.CHECKER) })
        HubRow(AppIcon.DOWNLOAD, stringResource(R.string.downloads_title), onClick = { open(SettingsPage.DOWNLOADS) })
        HubRow(AppIcon.ARCHIVE, stringResource(R.string.settings_data_title), value = stringResource(R.string.settings_data_sub), divider = false, onClick = { open(SettingsPage.DATA) })
    }
}

@Composable
private fun TraceRow() {
    val context = LocalContext.current.applicationContext
    var on by remember { mutableStateOf(PageTrace.enabled) }
    HubToggleRow(AppIcon.SEARCH, stringResource(R.string.trace_title), on, { value ->
        PageTrace.enable(context, value)
        on = value
    })
}

@Composable
private fun CustomTiles(notifyOn: Boolean, open: (SettingsPage) -> Unit) {
    val mode = ThemeChoice.mode
    val sun = mode == ThemeMode.LIGHT || (mode == ThemeMode.SYSTEM && !isSystemInDarkTheme())
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ArtTile(stringResource(R.string.theme_title), stringResource(themeLabel(mode)), Modifier.weight(1f), { open(SettingsPage.THEME) }) { SkyArt(sun) }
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
    Column(Modifier.fillMaxWidth()) {
        AppText(stringResource(R.string.settings_title), style = AppType.hero, maxLines = 1)
        AppText(stringResource(status), style = AppType.label, color = Theme.colors.accentBright, maxLines = 2)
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
