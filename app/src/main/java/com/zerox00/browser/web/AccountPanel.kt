package com.zerox00.browser.web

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
import com.zerox00.browser.BottomSheet
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.components.SectionTitle
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.components.GlassCard
import com.zerox00.browser.designsystem.components.GlassField
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.sites.Site

@Composable
internal fun AccountsOverlay(site: Site, onClose: () -> Unit, onAccount: (Boolean) -> Unit) {
    val context = LocalContext.current
    val actions = remember(site.key) { AccountActions(context, site, onAccount) }
    BottomSheet(onClose) { AccountPanel(actions, actions.current()) }
}

@Composable
private fun AccountPanel(actions: AccountActions, current: Int) {
    var pasting by remember { mutableStateOf(-1) }
    var pending by remember { mutableStateOf(-1) }
    var renaming by remember { mutableStateOf(-1) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(AppIcon.GHOST, stringResource(R.string.accounts_title))
            if (!SiteProfile.supported()) {
                AppText(stringResource(R.string.accounts_unsupported), style = AppType.caption, color = Theme.colors.accentBright, maxLines = 5)
            }
            repeat(AccountSlots.COUNT) { slot ->
                val label = actions.name(slot) ?: stringResource(R.string.accounts_slot, slot + 1)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(label, { if (slot == current) actions.switchTo(slot) else pending = slot }, Modifier.weight(1f), primary = slot == current)
                    GlassButton(stringResource(R.string.accounts_rename), { renaming = slot }, icon = AppIcon.EDIT, iconOnly = true)
                    GlassButton(stringResource(R.string.accounts_paste), { pasting = slot }, icon = AppIcon.COOKIE, iconOnly = true)
                    if (slot != current) {
                        GlassButton(stringResource(R.string.accounts_duplicate), { actions.duplicate(current, slot) }, icon = AppIcon.EXPORT, iconOnly = true)
                    }
                }
            }
            if (pending >= 0) SwitchConfirm(pending, { actions.switchTo(pending) }, { pending = -1 })
            if (actions.rotationClears()) {
                AppText(stringResource(R.string.accounts_rotate_warning), style = AppType.caption, color = Theme.colors.accentBright, maxLines = 6)
            }
            if (pasting >= 0) CookiePaste(pasting, { actions.paste(pasting, it) }, { pasting = -1 })
            if (renaming >= 0) {
                RenameField(renaming, actions.name(renaming), { actions.rename(renaming, it); renaming = -1 }, { renaming = -1 })
            }
    }
}

@Composable
private fun RenameField(slot: Int, current: String?, onSave: (String) -> Unit, onCancel: () -> Unit) {
    var text by remember { mutableStateOf(current.orEmpty()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppText(stringResource(R.string.accounts_rename_title, slot + 1), style = AppType.label)
        GlassField(
            value = text,
            onValueChange = { if (it.length <= AccountSlots.NAME_MAX) text = it },
            hint = stringResource(R.string.accounts_rename_hint),
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(stringResource(R.string.accounts_paste_save), { onSave(text) }, primary = true, icon = AppIcon.CHECK)
            GlassButton(stringResource(R.string.accounts_paste_cancel), onCancel, icon = AppIcon.CROSS)
        }
    }
}

@Composable
private fun SwitchConfirm(slot: Int, onGo: () -> Unit, onCancel: () -> Unit) {
    AppText(stringResource(R.string.account_switch_ask), style = AppType.caption, color = Theme.colors.accentBright, maxLines = 4)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.account_switch_go, slot + 1), onGo, primary = true, icon = AppIcon.CHECK)
        GlassButton(stringResource(R.string.accounts_paste_cancel), onCancel, icon = AppIcon.CROSS)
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
