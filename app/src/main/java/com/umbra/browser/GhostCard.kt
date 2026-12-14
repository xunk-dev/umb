package com.umbra.browser

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.BackHeader
import com.umbra.browser.designsystem.components.DeviceArt
import com.umbra.browser.designsystem.components.DeviceTile
import com.umbra.browser.designsystem.components.GroupLabel
import com.umbra.browser.designsystem.components.HeroPanel
import com.umbra.browser.designsystem.components.HubRow
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.components.StatusPill
import com.umbra.browser.designsystem.components.TileGrid
import com.umbra.browser.designsystem.components.ToggleSwitch
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.ghost.GhostDevices
import com.umbra.browser.ghost.GhostPresets
import com.umbra.browser.ghost.GhostProfile

private val PRESET_TILES = listOf("win_laptop", "win_desktop", "mac", "linux", "android", GhostPresets.RANDOM)

@Composable
fun GhostCard(onBack: () -> Unit, open: (SettingsPage) -> Unit) {
    val editor = rememberGhostEditor()
    val profile = editor.profile
    BackHeader(stringResource(R.string.ghost_title), stringResource(R.string.common_back), onBack) {
        StatusPill(stringResource(if (profile.on) R.string.state_on else R.string.state_off), profile.on)
    }
    GhostHero(profile) { editor.change(profile.copy(on = it)) }
    AppText(stringResource(R.string.ghost_hint), style = AppType.small, color = Theme.colors.textMuted)
    if (profile.on) {
        GroupLabel(stringResource(R.string.ghost_presets))
        PresetGrid(profile, editor::change)
        AppText(stringResource(R.string.ghost_presets_hint), style = AppType.small, color = Theme.colors.textMuted)
        GroupLabel(stringResource(R.string.ghost_group_exact))
        GhostLinks(open)
        GhostWarnings(profile)
    }
}

@Composable
private fun GhostHero(profile: GhostProfile, onToggle: (Boolean) -> Unit) {
    val colors = Theme.colors
    val names = heroNames(profile)
    HeroPanel(glow = profile.on) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            DeviceArt(artForProfile(profile), if (profile.on) colors.accentBright else colors.textMuted, width = 64.dp, animate = profile.on)
            Column(Modifier.weight(1f)) {
                AppText(stringResource(R.string.ghost_sees_you_as), style = AppType.caption, color = colors.textMuted, maxLines = 1)
                AppText(names.first, style = AppType.heading.copy(fontWeight = FontWeight.SemiBold), maxLines = 2)
                if (names.second.isNotEmpty()) AppText(names.second, style = AppType.caption, color = colors.accentBright, maxLines = 2)
            }
            ToggleSwitch(profile.on, onToggle, stringResource(R.string.ghost_toggle))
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
private fun platformLabel(platform: String): String = stringResource(
    when (platform) {
        "Win32" -> R.string.ghost_platform_windows
        "MacIntel" -> R.string.ghost_platform_mac
        "Linux armv81" -> R.string.ghost_platform_android
        else -> R.string.ghost_platform_linux
    },
)

@Composable
private fun PresetGrid(profile: GhostProfile, change: (GhostProfile) -> Unit) {
    TileGrid(PRESET_TILES, columns = 3) { id, modifier ->
        val label = GHOST_PRESET_LABELS.first { it.first == id }.second
        DeviceTile(artForPreset(id), stringResource(label), profile.preset == id, { change(GhostPresets.apply(profile, id)) }, modifier)
    }
}

@Composable
private fun GhostLinks(open: (SettingsPage) -> Unit) {
    val models = localDigits(GhostDevices.all.size.toString(), arabicUi())
    HubRows {
        HubRow(AppIcon.LAYERS, stringResource(R.string.ghost_catalog), value = stringResource(R.string.ghost_models_count, models), onClick = { open(SettingsPage.GHOST_CATALOG) })
        HubRow(AppIcon.SERVER, stringResource(R.string.ghost_manual_title), onClick = { open(SettingsPage.GHOST_MANUAL) })
        HubRow(AppIcon.SHIELD, stringResource(R.string.ghost_privacy_title), onClick = { open(SettingsPage.GHOST_PRIVACY) })
        SelfCheckRow()
    }
}
