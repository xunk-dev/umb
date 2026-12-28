package com.zerox00.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.HubCard
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostConflict
import com.zerox00.browser.ghost.GhostPresets
import com.zerox00.browser.ghost.GhostProfile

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
