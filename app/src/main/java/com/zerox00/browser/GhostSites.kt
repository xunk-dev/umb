package com.zerox00.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.BackHeader
import com.zerox00.browser.designsystem.components.DeviceArt
import com.zerox00.browser.designsystem.components.HeroPanel
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.HubCard
import com.zerox00.browser.designsystem.components.HubChevron
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.IconChip
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.ghost.GhostSiteProfile
import com.zerox00.browser.ghost.GhostTemplates
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.SiteDefaults
import com.zerox00.browser.sites.SiteStore
import com.zerox00.browser.sites.label

@Composable
fun GhostSites(onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val editor = rememberGhostEditor()
    val profile = editor.profile
    val sites = remember { SiteStore(context).load().filter { it.id != SiteDefaults.CHECK } }
    var choices by remember { mutableStateOf(editor.store.siteChoices()) }
    val templates = remember { GhostTemplates(context).all().toMap() }
    var open by remember { mutableStateOf<Site?>(null) }
    var resetting by remember { mutableStateOf(false) }
    BackHeader(stringResource(R.string.ghost_sites), stringResource(R.string.common_back), onBack)
    if (!profile.on) GhostOffBanner { editor.change(profile.copy(on = true)) }
    if (sites.isEmpty()) NoSites() else SiteList(sites, profile, choices, templates) { open = it }
    if (sites.any { it.key in choices }) {
        HubButton(stringResource(R.string.ghost_sites_reset), { resetting = true }, Modifier.fillMaxWidth(), primary = false, icon = AppIcon.RETRY)
    }
    open?.let { site ->
        OverlaySlot {
            SiteDeviceSheet(site, profile, choices[site.key].orEmpty(), templates, { id ->
                editor.store.chooseForSite(site.key, id)
                choices = editor.store.siteChoices()
            }) { open = null }
        }
    }
    if (resetting) {
        OverlaySlot {
            ResetSheet({
                editor.store.clearSiteChoices()
                choices = emptyMap()
            }) { resetting = false }
        }
    }
}

@Composable
private fun GhostOffBanner(onTurnOn: () -> Unit) {
    HeroPanel(glow = false, spacing = 12.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap), verticalAlignment = Alignment.CenterVertically) {
            IconChip(AppIcon.WARN)
            Column(Modifier.weight(1f)) {
                AppText(stringResource(R.string.ghost_sites_off), style = AppType.rowTitle, maxLines = 2)
                AppText(stringResource(R.string.ghost_sites_off_note), style = AppType.caption, color = Theme.colors.textMuted, maxLines = 4)
            }
        }
        HubButton(stringResource(R.string.ghost_sites_off_action), onTurnOn, Modifier.fillMaxWidth(), icon = AppIcon.GHOST)
    }
}

@Composable
private fun NoSites() {
    HubCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap), verticalAlignment = Alignment.CenterVertically) {
            IconChip(AppIcon.SITES, on = false)
            AppText(stringResource(R.string.ghost_sites_empty), Modifier.weight(1f), AppType.small, Theme.colors.textMuted, maxLines = 4)
        }
    }
}

@Composable
private fun SiteList(
    sites: List<Site>,
    profile: GhostProfile,
    choices: Map<String, String>,
    templates: Map<String, GhostProfile>,
    onOpen: (Site) -> Unit,
) {
    HubRows {
        sites.forEachIndexed { index, site ->
            val choice = GhostSiteProfile.known(choices[site.key].orEmpty(), templates)
            val look = siteLook(site, GhostSiteProfile.wear(profile, choice, site.key, templates))
            SiteRow(site, look, profile.on, choice, index < sites.lastIndex) { onOpen(site) }
        }
    }
}

@Composable
private fun SiteRow(site: Site, look: SiteLook, on: Boolean, choice: String, divider: Boolean, onClick: () -> Unit) {
    val colors = Theme.colors
    val line = colors.cardBorder
    val name = site.label(LocalContext.current)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .drawBehind {
                if (divider) drawLine(line, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx())
            }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SiteDisc(site, name, 40.dp)
        Column(Modifier.weight(1f)) {
            AppText(name, style = AppType.rowTitle, maxLines = 1)
            AppText(look.title, style = AppType.label, color = colors.textSecondary, maxLines = 2)
            AppText(look.specs, style = AppType.caption, color = colors.textMuted, maxLines = 3)
            AppText(siteStatus(on, choice), style = AppType.caption, color = if (choice.isEmpty()) colors.textMuted else colors.accentBright, maxLines = 2)
        }
        DeviceArt(look.art, if (on) colors.accentBright else colors.textMuted, width = 48.dp)
        HubChevron()
    }
}

@Composable
private fun siteStatus(on: Boolean, choice: String): String = when {
    choice.isEmpty() -> stringResource(R.string.ghost_site_global)
    on -> stringResource(R.string.ghost_site_own)
    else -> stringResource(R.string.ghost_site_saved, choiceLabel(choice))
}

@Composable
private fun ResetSheet(onReset: () -> Unit, onClose: () -> Unit) {
    BottomSheet(onClose) {
        val close = LocalSheetClose.current
        AppText(stringResource(R.string.ghost_sites_reset), Modifier.fillMaxWidth(), AppType.heading)
        AppText(stringResource(R.string.ghost_sites_reset_note), Modifier.fillMaxWidth(), AppType.small, Theme.colors.textMuted, maxLines = 4)
        HubButton(stringResource(R.string.ghost_sites_reset), {
            close {
                onReset()
                onClose()
            }
        }, Modifier.fillMaxWidth(), icon = AppIcon.RETRY)
        HubButton(stringResource(R.string.editor_cancel), { close(onClose) }, Modifier.fillMaxWidth(), primary = false, icon = AppIcon.CROSS)
    }
}
