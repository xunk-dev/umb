package com.zerox00.browser

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.designsystem.components.DeviceArtKind
import com.zerox00.browser.ghost.GhostDevices
import com.zerox00.browser.ghost.GhostPresets
import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.ghost.GhostSiteProfile
import com.zerox00.browser.ghost.agentFamilyOf
import com.zerox00.browser.sites.AgentKind
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.mode

internal data class SiteLook(val art: DeviceArtKind, val title: String, val specs: String)

@Composable
internal fun siteLook(site: Site, profile: GhostProfile): SiteLook {
    val shown = if (profile.on) profile.clean() else GhostProfile()
    val specs = lookSpecs(shown)
    if (shown.platform.isNotEmpty()) return SiteLook(artForProfile(shown), lookTitle(shown), specs)
    val custom = site.agent == AgentKind.CUSTOM && site.customAgent.isNotBlank()
    val agent = shown.agent.ifEmpty { if (custom) site.customAgent else "" }
    val desktop = agent.isEmpty() && site.mode == AgentKind.DESKTOP
    val fallback = when {
        agent.isNotEmpty() -> R.string.ghost_site_custom_agent
        desktop -> R.string.ghost_site_desktop_browser
        else -> R.string.ghost_real_device
    }
    val art = if (desktop) DeviceArtKind.LINUX else artForAgent(agent)
    val title = if (shown.name.isNotEmpty()) shown.name.isolated() else stringResource(fallback)
    return SiteLook(art, title, specs)
}

private fun artForAgent(agent: String): DeviceArtKind = when (agentFamilyOf(agent)) {
    "windows" -> DeviceArtKind.LAPTOP
    "mac" -> DeviceArtKind.MAC
    "linux" -> DeviceArtKind.LINUX
    else -> DeviceArtKind.PHONE
}

@Composable
private fun lookTitle(profile: GhostProfile): String {
    val device = GhostDevices.find(profile.preset)
    if (device != null) return device.model.isolated()
    if (profile.preset == GhostPresets.RANDOM) {
        return stringResource(R.string.ghost_site_random, platformLabel(profile.platform))
    }
    if (profile.preset.isNotEmpty()) return choiceLabel(profile.preset)
    return if (profile.name.isNotEmpty()) profile.name.isolated() else platformLabel(profile.platform)
}

@Composable
internal fun choiceLabel(choice: String): String {
    if (choice.startsWith(GhostSiteProfile.TEMPLATE)) return choice.removePrefix(GhostSiteProfile.TEMPLATE).isolated()
    GhostDevices.find(choice)?.let { return it.model.isolated() }
    val label = GHOST_PRESET_LABELS.firstOrNull { it.first == choice }?.second ?: R.string.ghost_site_global
    return stringResource(label)
}

@Composable
private fun lookSpecs(profile: GhostProfile): String {
    val parts = listOfNotNull(
        GhostDevices.find(profile.preset)?.cpu?.takeIf { it.isNotEmpty() }?.isolated(),
        profile.cores.takeIf { it > 0 }?.let { stringResource(R.string.ghost_spec_cores, it) },
        profile.memory.takeIf { it > 0.0 }?.let { stringResource(R.string.ghost_spec_memory, trimmed(it)) },
        if (profile.width > 0 && profile.height > 0) "${profile.width}×${profile.height}".isolated() else null,
    )
    return if (parts.isEmpty()) stringResource(R.string.ghost_site_real_specs) else parts.joinToString(" · ")
}
