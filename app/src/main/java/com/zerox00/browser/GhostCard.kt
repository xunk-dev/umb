package com.zerox00.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.BackHeader
import com.zerox00.browser.designsystem.components.DeviceTile
import com.zerox00.browser.designsystem.components.HubChevron
import com.zerox00.browser.designsystem.components.TileGrid
import com.zerox00.browser.designsystem.components.ToggleSwitch
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostDevices
import com.zerox00.browser.ghost.GhostPresets
import com.zerox00.browser.ghost.GhostProfile

private val PRESET_TILES = listOf("win_laptop", "win_desktop", "mac", "linux", "android", GhostPresets.RANDOM)
private const val NO_PRESET = "-"

@Composable
fun GhostCard(onBack: () -> Unit, open: (SettingsPage) -> Unit) {
    val editor = rememberGhostEditor()
    val profile = editor.profile
    var sheet by remember { mutableStateOf<PrivacySheet?>(null) }
    BackHeader(stringResource(R.string.ghost_title), stringResource(R.string.common_back), onBack) {
        ToggleSwitch(profile.on, { editor.change(profile.copy(on = it)) }, stringResource(R.string.ghost_toggle))
    }
    GhostStage(profile)
    GhostName(profile) { open(SettingsPage.GHOST_CATALOG) }
    PresetGrid(if (profile.on) profile.preset else NO_PRESET) {
        editor.change(GhostPresets.apply(profile.copy(on = true), it))
    }
    GhostFacts(profile, { open(SettingsPage.GHOST_PRIVACY) }) { sheet = it }
    if (profile.on) GhostWarnings(profile)
    GhostDock(open)
    if (!profile.on) ExpandNote(R.string.ghost_off_short, listOf(R.string.ghost_hint))
    sheet?.let { shown -> OverlaySlot { PrivacySheetHost(shown, editor) { sheet = null } } }
}

@Composable
private fun GhostName(profile: GhostProfile, onCatalog: () -> Unit) {
    val colors = Theme.colors
    val names = heroNames(profile)
    val spec = names.second.ifEmpty { if (profile.on) stringResource(R.string.ghost_site_real_specs) else "" }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        AppText(names.first, style = AppType.title, maxLines = 2, align = TextAlign.Center)
        if (spec.isNotEmpty()) AppText(spec, style = AppType.small, color = colors.textMuted, maxLines = 2, align = TextAlign.Center)
        Row(
            Modifier
                .height(AppSpace.Touch)
                .clickable(role = Role.Button, onClick = onCatalog),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(stringResource(R.string.ghost_catalog), style = AppType.label, color = colors.accentBright, maxLines = 1)
            HubChevron(tint = colors.accentBright)
        }
    }
}

@Composable
private fun heroNames(profile: GhostProfile): Pair<String, String> {
    val device = GhostDevices.find(profile.preset)
    val preset = GHOST_PRESET_LABELS.firstOrNull { it.first == profile.preset && it.first.isNotEmpty() }?.second
    val title = when {
        !profile.on -> stringResource(R.string.ghost_real_device)
        device != null -> device.model.isolated()
        profile.name.isNotEmpty() -> profile.name
        preset != null -> stringResource(preset)
        profile.platform.isNotEmpty() -> platformLabel(profile.platform)
        else -> stringResource(R.string.ghost_real_device)
    }
    val sub = when {
        !profile.on -> ""
        device != null -> device.cpu.isolated()
        profile.cores > 0 && profile.width > 0 -> specLine(profile)
        else -> ""
    }
    return title to sub
}

@Composable
internal fun specLine(profile: GhostProfile): String {
    val text = stringResource(R.string.ghost_spec_line, profile.cores, trimmed(profile.memory), profile.width, profile.height)
    return text.isolated()
}

@Composable
internal fun platformLabel(platform: String): String = stringResource(
    when (platform) {
        "Win32" -> R.string.ghost_platform_windows
        "MacIntel" -> R.string.ghost_platform_mac
        "Linux armv81" -> R.string.ghost_platform_android
        else -> R.string.ghost_platform_linux
    },
)

@Composable
internal fun PresetGrid(selected: String, onPick: (String) -> Unit) {
    TileGrid(PRESET_TILES, columns = 3) { id, modifier ->
        val label = GHOST_PRESET_LABELS.first { it.first == id }.second
        DeviceTile(artForPreset(id), stringResource(label), selected == id, { onPick(id) }, modifier)
    }
}
