package com.umbra.browser.web

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.unit.dp
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GlassButton
import com.umbra.browser.designsystem.components.SectionTitle
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.components.GlassCard
import com.umbra.browser.designsystem.components.GlassField
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.sites.Site

@Composable
internal fun AccountsOverlay(site: Site, onAccount: (Boolean) -> Unit) {
    val context = LocalContext.current
    val actions = remember(site.key) { AccountActions(context, site, onAccount) }
    var open by remember { mutableStateOf(false) }
    val current = actions.current()
    BackHandler(open) { open = false }
    Box(Modifier.fillMaxSize()) {
        GlassButton(
            text = (current + 1).toString() + "/" + AccountSlots.COUNT,
            icon = AppIcon.GHOST,
            description = stringResource(R.string.accounts_chip, current + 1, AccountSlots.COUNT),
            onClick = { open = !open },
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp).background(Theme.colors.background, AppShape.Field),
        )
        if (open) AccountPanel(actions, current)
    }
}

@Composable
private fun AccountPanel(actions: AccountActions, current: Int) {
    var pasting by remember { mutableStateOf(-1) }
    GlassCard(Modifier.padding(top = 56.dp, start = 8.dp, end = 8.dp).fillMaxWidth().background(Theme.colors.background, AppShape.Tile)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(AppIcon.GHOST, stringResource(R.string.accounts_title))
            if (!SiteProfile.supported()) {
                AppText(stringResource(R.string.accounts_unsupported), style = AppType.caption, color = Theme.colors.accentBright, maxLines = 5)
            }
            repeat(AccountSlots.COUNT) { slot ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(stringResource(R.string.accounts_slot, slot + 1), { actions.switchTo(slot) }, Modifier.weight(1f), primary = slot == current)
                    GlassButton(stringResource(R.string.accounts_paste), { pasting = slot }, Modifier.weight(1f), icon = AppIcon.COOKIE)
                }
            }
            if (actions.rotationClears()) {
                AppText(stringResource(R.string.accounts_rotate_warning), style = AppType.caption, color = Theme.colors.accentBright, maxLines = 6)
            }
            if (pasting >= 0) CookiePaste(pasting, { actions.paste(pasting, it) }, { pasting = -1 })
        }
    }
}

@Composable
private fun CookiePaste(slot: Int, onSave: (String) -> Unit, onCancel: () -> Unit) {
    var text by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppText(stringResource(R.string.accounts_paste_title, slot + 1), style = AppType.label)
        GlassField(
            value = text,
            onValueChange = { text = it },
            hint = stringResource(R.string.accounts_paste_hint),
            modifier = Modifier.heightIn(min = 120.dp, max = 200.dp),
            ltr = true,
            singleLine = false,
        )
        AppText(stringResource(R.string.accounts_paste_note), style = AppType.caption, maxLines = 5)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(stringResource(R.string.accounts_paste_save), {
                val pasted = text
                text = ""
                onSave(pasted)
            }, primary = true, icon = AppIcon.CHECK)
            GlassButton(stringResource(R.string.accounts_paste_cancel), {
                text = ""
                onCancel()
            }, icon = AppIcon.CROSS)
        }
    }
}
