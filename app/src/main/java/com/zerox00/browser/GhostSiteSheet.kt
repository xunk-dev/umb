package com.zerox00.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.DeviceArt
import com.zerox00.browser.designsystem.components.GroupLabel
import com.zerox00.browser.designsystem.components.HeroPanel
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.RadioMark
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostDevices
import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.ghost.GhostSiteProfile
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.label

@Composable
internal fun SiteDeviceSheet(
    site: Site,
    base: GhostProfile,
    stored: String,
    templates: Map<String, GhostProfile>,
    onSave: (String) -> Unit,
    onClose: () -> Unit,
) {
    var draft by remember(site.key) { mutableStateOf(GhostSiteProfile.known(stored, templates)) }
    var catalog by remember(site.key) { mutableStateOf(GhostDevices.find(draft) != null) }
    val running = base.copy(on = true)
    val preview = GhostSiteProfile.wear(running, draft, site.key, templates)
    BottomSheet(onClose, footer = { SheetActions(onClose) { if (draft != stored) onSave(draft) } }) {
        SheetTitle(site)
        SitePreview(site, preview, base.on)
        GhostWarnings(preview)
        GlobalChoice(site, running, draft.isEmpty()) { draft = "" }
        TemplateChoices(templates.keys.toList(), draft) { draft = it }
        GroupLabel(stringResource(R.string.ghost_presets), Modifier.fillMaxWidth())
        PresetGrid(draft) { draft = it }
        HubRows {
            HubRow(
                AppIcon.LAYERS, stringResource(R.string.ghost_catalog), divider = false, on = GhostDevices.find(draft) != null,
                value = if (catalog) stringResource(R.string.proxy_less) else stringResource(R.string.proxy_more),
                onClick = { catalog = !catalog },
            )
        }
        if (catalog) CatalogPicker(draft, { GhostSiteProfile.wear(running, it.id, site.key) }) { draft = it }
    }
}

@Composable
private fun SheetTitle(site: Site) {
    val name = site.label(LocalContext.current)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap), verticalAlignment = Alignment.CenterVertically) {
        SiteDisc(site, name, 36.dp)
        AppText(name, Modifier.weight(1f), AppType.heading, maxLines = 1)
    }
}

@Composable
private fun SitePreview(site: Site, preview: GhostProfile, on: Boolean) {
    val colors = Theme.colors
    val look = siteLook(site, preview)
    HeroPanel(glow = on) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            DeviceArt(look.art, colors.accentBright, width = 64.dp, animate = true)
            Column(Modifier.weight(1f)) {
                val lead = if (on) R.string.ghost_sees_you_as else R.string.ghost_site_preview_off
                AppText(stringResource(lead), style = AppType.caption, color = colors.textMuted, maxLines = 2)
                AppText(look.title, style = AppType.heading.copy(fontWeight = FontWeight.SemiBold), maxLines = 2)
                AppText(look.specs, style = AppType.caption, color = colors.accentBright, maxLines = 3)
            }
        }
    }
}

@Composable
private fun GlobalChoice(site: Site, running: GhostProfile, selected: Boolean, onPick: () -> Unit) {
    HubRows {
        HubRow(
            AppIcon.GHOST, stringResource(R.string.ghost_site_global), subtitle = siteLook(site, running).title,
            on = selected, divider = false, onClick = onPick, trailing = { RadioMark(selected) },
        )
    }
}

@Composable
private fun SheetActions(onClose: () -> Unit, onDone: () -> Unit) {
    val close = LocalSheetClose.current
    HubButton(stringResource(R.string.common_done), {
        close {
            onDone()
            onClose()
        }
    }, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
    HubButton(stringResource(R.string.editor_cancel), { close(onClose) }, Modifier.fillMaxWidth(), primary = false, icon = AppIcon.CROSS)
}

@Composable
private fun TemplateChoices(names: List<String>, draft: String, onPick: (String) -> Unit) {
    GroupLabel(stringResource(R.string.ghost_templates), Modifier.fillMaxWidth())
    if (names.isEmpty()) {
        AppText(stringResource(R.string.ghost_site_templates_hint), Modifier.fillMaxWidth(), AppType.small, Theme.colors.textMuted)
        return
    }
    HubRows {
        names.forEachIndexed { index, name ->
            val id = GhostSiteProfile.TEMPLATE + name
            HubRow(
                AppIcon.ARCHIVE, name, on = draft == id, divider = index < names.lastIndex,
                onClick = { onPick(id) }, trailing = { RadioMark(draft == id) },
            )
        }
    }
}
