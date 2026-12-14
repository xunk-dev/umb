package com.umbra.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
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
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.BackHeader
import com.umbra.browser.designsystem.components.HubCard
import com.umbra.browser.designsystem.components.HubRow
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.ghost.GhostConflict
import com.umbra.browser.ghost.GhostPresets
import com.umbra.browser.ghost.GhostProfile
import com.umbra.browser.ghost.GhostStore
import com.umbra.browser.sites.SiteStore
import com.umbra.browser.sites.label

internal val GHOST_PRESET_LABELS = listOf(
    "" to R.string.ghost_preset_manual,
    "win_laptop" to R.string.ghost_preset_win_laptop,
    "win_desktop" to R.string.ghost_preset_win_desktop,
    "mac" to R.string.ghost_preset_mac,
    "linux" to R.string.ghost_preset_linux,
    "android" to R.string.ghost_preset_android,
    GhostPresets.RANDOM to R.string.ghost_preset_random,
)

@Composable
fun GhostSites(onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val store = remember { GhostStore(context) }
    val sites = remember { SiteStore(context).load().filter { it.key != "test" && it.key != "check" } }
    var choices by remember { mutableStateOf(sites.associate { it.key to store.siteChoice(it.key) }) }
    val order = listOf("") + GHOST_PRESET_LABELS.map { it.first }.filter { it.isNotEmpty() }
    BackHeader(stringResource(R.string.ghost_sites), stringResource(R.string.common_back), onBack)
    if (sites.isEmpty()) return
    HubRows {
        sites.forEachIndexed { index, site ->
            val current = choices[site.key].orEmpty()
            val label = GHOST_PRESET_LABELS.firstOrNull { it.first == current }?.second ?: R.string.ghost_site_global
            HubRow(AppIcon.PHONE, site.label(context), value = stringResource(label), on = current.isNotEmpty(), divider = index < sites.lastIndex, onClick = {
                val next = order[(order.indexOf(current) + 1) % order.size]
                store.chooseForSite(site.key, next)
                choices = choices + (site.key to next)
            })
        }
    }
}

@Composable
internal fun GhostWarnings(profile: GhostProfile) {
    val conflicts = profile.conflicts()
    if (conflicts.isEmpty()) return
    HubCard(spacing = 8.dp) {
        conflicts.forEach { conflict ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                AppIconView(AppIcon.WARN, Theme.colors.accentBright, Modifier.size(18.dp), size = 18.dp)
                AppText(stringResource(warningText(conflict)), Modifier.weight(1f), AppType.small, Theme.colors.textSecondary, maxLines = 6)
            }
        }
    }
}

private fun warningText(conflict: GhostConflict): Int = when (conflict) {
    GhostConflict.AGENT_SYSTEM -> R.string.ghost_warn_agent
    GhostConflict.PHONE_SCREEN -> R.string.ghost_warn_phone_screen
    GhostConflict.DESKTOP_SCREEN -> R.string.ghost_warn_desktop_screen
    GhostConflict.CORES -> R.string.ghost_warn_cores
    GhostConflict.MEMORY -> R.string.ghost_warn_memory
    GhostConflict.LANG_ZONE -> R.string.ghost_warn_lang_zone
    GhostConflict.FONTS -> R.string.ghost_warn_fonts
    GhostConflict.GPU -> R.string.ghost_warn_gpu
    GhostConflict.GPU_SYSTEM -> R.string.ghost_warn_gpu_system
}
