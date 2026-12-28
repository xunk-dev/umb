package com.zerox00.browser

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GroupLabel
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.HubToggleRow
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.lock.LockStore
import com.zerox00.browser.sites.SiteDefaults
import com.zerox00.browser.web.BrowserActivity
import com.zerox00.browser.web.VpnGuard

@Composable
fun SecurityCenter(open: (SettingsPage) -> Unit) {
    val state = liveSecurityState(LocalContext.current.applicationContext)
    SecuritySummary(state) { open(SettingsPage.PIN) }
    ConnectionRows(state, open)
    IdentityRows(state, open)
    PhoneRows(state, open)
}

@Composable
private fun ConnectionRows(state: SecurityState, open: (SettingsPage) -> Unit) {
    val context = LocalContext.current
    var vpn by remember { mutableStateOf(VpnGuard.enabled) }
    val missing = state.cells[0].detail.takeIf { vpn }
    val vpnNote = when {
        missing != null -> stringResource(R.string.vpn_state_missing)
        vpn -> stringResource(R.string.state_on)
        else -> stringResource(R.string.vpn_state_off)
    }
    GroupLabel(stringResource(R.string.sec_group_connection))
    HubRows {
        HubToggleRow(AppIcon.SHIELD, stringResource(R.string.vpn_title), vpn, {
            vpn = it
            VpnGuard.set(context.applicationContext, it)
        }, subtitle = vpnNote, alert = missing != null)
        if (vpn) AppText(stringResource(R.string.vpn_hint), Modifier.padding(vertical = 8.dp), AppType.small, Theme.colors.textMuted)
        val proxy = state.cells[1].detail
        HubRow(AppIcon.GLOBE, stringResource(R.string.proxy_title), on = state.proxy, divider = false, onClick = { open(SettingsPage.PROXY) },
            subtitle = proxy ?: stateWord(state.proxy), alert = !state.proxy && proxy != null)
    }
}

@Composable
private fun IdentityRows(state: SecurityState, open: (SettingsPage) -> Unit) {
    val context = LocalContext.current
    GroupLabel(stringResource(R.string.sec_group_identity))
    HubRows {
        HubRow(AppIcon.GHOST, stringResource(R.string.ghost_title), on = state.ghost, onClick = { open(SettingsPage.GHOST) }, subtitle = stateWord(state.ghost))
        HubRow(AppIcon.SELF_CHECK, stringResource(R.string.selfcheck_title), on = false, divider = false, subtitle = stringResource(R.string.selfcheck_sub), onClick = {
            context.startActivity(BrowserActivity.intent(context, SiteDefaults.CHECK))
        })
    }
}

@Composable
private fun PhoneRows(state: SecurityState, open: (SettingsPage) -> Unit) {
    val context = LocalContext.current
    val blocked = LockStore(context).captureBlocked()
    GroupLabel(stringResource(R.string.sec_group_phone))
    HubRows {
        HubRow(AppIcon.LOCK, stringResource(R.string.lock_card_title), on = state.lock, onClick = { open(SettingsPage.PIN) }, subtitle = stateWord(state.lock))
        HubRow(AppIcon.EYE, stringResource(R.string.capture_title), on = blocked, onClick = { open(SettingsPage.PIN) },
            subtitle = stringResource(if (blocked) R.string.capture_blocked else R.string.capture_allowed))
        HubRow(AppIcon.COOKIE, stringResource(R.string.session_title), on = false, divider = false, onClick = { open(SettingsPage.DATA) },
            subtitle = stringResource(R.string.session_sub))
    }
}

@Composable
private fun stateWord(on: Boolean): String = stringResource(if (on) R.string.state_on else R.string.state_off)
