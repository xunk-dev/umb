package com.zerox00.browser.web

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.BottomSheet
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.sites.Site

internal enum class Panel { NONE, MENU, ACCOUNTS, REPLAY, MEDIA, QUICK, SEEN }

@Composable
internal fun MenuSheet(controller: BrowserController, site: Site, open: (Panel) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val slot = AccountSlots(context).current(site.key) + 1
    BottomSheet(onClose) {
        AppText(site.name, Modifier.fillMaxWidth(), AppType.title, maxLines = 1)
        HubRows {
            HubRow(AppIcon.GHOST, stringResource(R.string.accounts_title), value = "$slot/${AccountSlots.COUNT}", onClick = { open(Panel.ACCOUNTS) })
            if (controller.replay.available) HubRow(AppIcon.REPLAY, stringResource(R.string.replay_title), onClick = { open(Panel.REPLAY) })
            if (Stealth.supports(site.url)) StealthRow(controller, site, onClose)
            HubRow(AppIcon.SEARCH, stringResource(R.string.seen_title), onClick = { open(Panel.SEEN) })
            HubRow(AppIcon.RETRY, stringResource(R.string.switcher_reload), divider = false, onClick = {
                onClose()
                controller.reload()
            })
        }
    }
}

@Composable
private fun StealthRow(controller: BrowserController, site: Site, onClose: () -> Unit) {
    val context = LocalContext.current
    val on = Stealth.enabled(context, site.key)
    val state = stringResource(if (on) R.string.stealth_on else R.string.stealth_off)
    HubRow(AppIcon.GHOST, stringResource(R.string.stealth_title), value = state, on = on, onClick = {
        Stealth.toggle(context, site.key)
        onClose()
        controller.reload()
    })
}
