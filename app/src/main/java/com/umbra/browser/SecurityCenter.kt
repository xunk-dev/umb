package com.umbra.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.BackHeader
import com.umbra.browser.designsystem.components.GroupLabel
import com.umbra.browser.designsystem.components.HubRow
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.components.HubToggleRow
import com.umbra.browser.designsystem.components.OrbitBadge
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.web.BrowserActivity
import com.umbra.browser.web.VpnGuard

private const val CHECK_SITE = "check"

@Composable
fun SecurityCenter(onBack: () -> Unit, open: (SettingsPage) -> Unit) {
    val context = LocalContext.current
    var vpn by remember { mutableStateOf(VpnGuard.enabled) }
    val state = remember(vpn) { SecurityState.read(context.applicationContext) }
    BackHeader(stringResource(R.string.sec_title), stringResource(R.string.common_back), onBack)
    ShieldSummary(state)
    GroupLabel(stringResource(R.string.sec_group_connection))
    HubRows {
        HubToggleRow(AppIcon.SHIELD, stringResource(R.string.vpn_title), vpn, {
            vpn = it
            VpnGuard.set(context.applicationContext, it)
        })
        HubRow(AppIcon.GLOBE, stringResource(R.string.proxy_title), value = state.cells[1].detail ?: stateWord(state.proxy), on = state.proxy, divider = false, onClick = { open(SettingsPage.PROXY) })
    }
    GroupLabel(stringResource(R.string.sec_group_identity))
    HubRows {
        HubRow(AppIcon.GHOST, stringResource(R.string.ghost_title), value = stateWord(state.ghost), on = state.ghost, onClick = { open(SettingsPage.GHOST) })
        HubRow(AppIcon.CHECK, stringResource(R.string.selfcheck_title), divider = false, onClick = {
            context.startActivity(BrowserActivity.intent(context, CHECK_SITE))
        })
    }
    GroupLabel(stringResource(R.string.sec_group_phone))
    HubRows {
        HubRow(AppIcon.LOCK, stringResource(R.string.lock_card_title), value = stateWord(state.lock), on = state.lock, onClick = { open(SettingsPage.PIN) })
        HubRow(AppIcon.COOKIE, stringResource(R.string.session_title), divider = false, onClick = { open(SettingsPage.DATA) })
    }
    AppText(stringResource(R.string.vpn_hint), style = AppType.small, color = Theme.colors.textMuted)
}

@Composable
private fun stateWord(on: Boolean): String = stringResource(if (on) R.string.state_on else R.string.state_off)

@Composable
private fun ShieldSummary(state: SecurityState) {
    val colors = Theme.colors
    val text = when {
        !state.lock -> stringResource(R.string.sec_missing_lock)
        state.active == state.total -> stringResource(R.string.sec_all_on)
        else -> stringResource(R.string.sec_partial, state.active, state.total)
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OrbitBadge(AppIcon.SHIELD)
        AppText(text, style = AppType.label, color = colors.accentBright, align = TextAlign.Center)
    }
}
