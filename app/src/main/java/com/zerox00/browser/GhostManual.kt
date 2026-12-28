package com.zerox00.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.BackHeader
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.ToggleSwitch
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostFix
import com.zerox00.browser.ghost.GhostPresets
import com.zerox00.browser.ghost.GhostProfile

internal enum class ManualPart(val title: Int, val icon: AppIcon) {
    NAME(R.string.ghost_name, AppIcon.FILE),
    PLATFORM(R.string.ghost_platform, AppIcon.LAYERS),
    POWER(R.string.ghost_power, AppIcon.GAUGE),
    SCREEN(R.string.ghost_screen, AppIcon.WIDE),
    GPU(R.string.ghost_gpu, AppIcon.SERVER),
    BROWSER(R.string.ghost_browser, AppIcon.USER),
}

@Composable
fun GhostManual(onBack: () -> Unit) {
    val editor = rememberGhostEditor()
    val profile = editor.profile
    var past by remember { mutableStateOf(emptyList<GhostProfile>()) }
    var part by remember { mutableStateOf<ManualPart?>(null) }
    var templates by remember { mutableStateOf(false) }
    val apply: (GhostProfile) -> Unit = { next ->
        if (next != editor.profile) {
            past = (past + editor.profile).takeLast(HISTORY)
            editor.change(next)
        }
    }
    BackHeader(stringResource(R.string.ghost_manual_title), stringResource(R.string.common_back), onBack)
    ManualHero(profile) { apply(GhostFix.fix(profile)) }
    ManualRows(profile, apply) { part = it }
    GhostWarnings(profile)
    AppText(stringResource(R.string.ghost_apply), style = AppType.small, color = Theme.colors.textMuted)
    ManualActions(
        canUndo = past.isNotEmpty(),
        onRandom = {
            past = (past + editor.profile).takeLast(HISTORY)
            editor.reload(editor.store.newIdentity(editor.profile.copy(preset = GhostPresets.RANDOM)))
        },
        onUndo = {
            past.lastOrNull()?.let { editor.change(it) }
            past = past.dropLast(1)
        },
        onTemplates = { templates = true },
        onRestore = { apply(GhostFix.restored(profile)) },
    )
    HubButton(stringResource(R.string.common_done), onBack, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
    part?.let { ManualSheet(it, profile, apply) { part = null } }
    if (templates) TemplateSheet(profile, apply) { templates = false }
}

private const val HISTORY = 10

@Composable
private fun ManualRows(profile: GhostProfile, apply: (GhostProfile) -> Unit, open: (ManualPart) -> Unit) {
    val desktop = GhostPresets.isDesktop(profile.platform)
    HubRows {
        ManualPart.entries.filter { it != ManualPart.GPU || desktop }.forEach { part ->
            HubRow(
                part.icon, stringResource(part.title), value = partValue(part, profile),
                divider = part != ManualPart.BROWSER || desktop, onClick = { open(part) },
            )
        }
        if (desktop) {
            val label = stringResource(R.string.ghost_touch)
            HubRow(AppIcon.SHIELD, label, divider = false, trailing = {
                ToggleSwitch(profile.hideTouch, { apply(profile.copy(hideTouch = it)) }, label)
            })
        }
    }
}

@Composable
private fun partValue(part: ManualPart, profile: GhostProfile): String {
    val auto = stringResource(R.string.ghost_auto)
    val real = stringResource(R.string.ghost_platform_real)
    return when (part) {
        ManualPart.NAME -> profile.name.ifEmpty { auto }
        ManualPart.PLATFORM -> if (profile.platform.isEmpty()) real else platformLabel(profile.platform)
        ManualPart.POWER -> if (profile.cores == 0 && profile.memory == 0.0) real else {
            val cores = if (profile.cores > 0) profile.cores.toString() else "–"
            val memory = if (profile.memory > 0.0) trimmed(profile.memory) else "–"
            stringResource(R.string.ghost_power_value, cores, memory).isolated()
        }
        ManualPart.SCREEN -> if (profile.width > 0 && profile.height > 0) "${profile.width} × ${profile.height}".isolated() else real
        ManualPart.GPU -> if (profile.gpu.isEmpty()) auto else stringResource(R.string.ghost_custom)
        ManualPart.BROWSER -> if (profile.agent.isEmpty()) auto else stringResource(R.string.ghost_custom)
    }
}

@Composable
private fun ManualActions(
    canUndo: Boolean,
    onRandom: () -> Unit,
    onUndo: () -> Unit,
    onTemplates: () -> Unit,
    onRestore: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HubButton(stringResource(R.string.ghost_random_phone), onRandom, Modifier.weight(1f), primary = false, icon = AppIcon.SHUFFLE)
        HubButton(stringResource(R.string.ghost_templates), onTemplates, Modifier.weight(1f), primary = false, icon = AppIcon.ARCHIVE)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (canUndo) HubButton(stringResource(R.string.ghost_undo), onUndo, Modifier.weight(1f), primary = false, icon = AppIcon.ARROW_LEFT)
        HubButton(stringResource(R.string.ghost_restore), onRestore, Modifier.weight(1f), primary = false, icon = AppIcon.RETRY)
    }
}
