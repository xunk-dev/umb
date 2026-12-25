package com.zerox00.browser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.FieldRow
import com.zerox00.browser.designsystem.components.GroupLabel
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.SegmentedControl
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostHints
import com.zerox00.browser.ghost.GhostPresets
import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.ghost.GhostScreen

private val CORE_CHOICES = listOf(4, 8, 12, 16)
private val PHONE_SCREENS = listOf(GhostScreen(360, 800, 3.0), GhostScreen(393, 873, 2.75), GhostScreen(412, 915, 2.625))
private val DESKTOP_SCREENS = listOf(GhostScreen(1366, 768, 1.0), GhostScreen(1920, 1080, 1.0), GhostScreen(2560, 1440, 1.0))

@Composable
internal fun NameField(draft: GhostProfile, edit: (GhostProfile) -> Unit) {
    HubRows {
        FieldRow(
            AppIcon.FILE, stringResource(R.string.ghost_name), draft.name, { edit(draft.copy(name = it.take(GhostProfile.MAX_NAME))) },
            hint = stringResource(R.string.ghost_name_hint), divider = false, ltr = false,
        )
    }
}

@Composable
internal fun ReadyChoices(part: ManualPart, draft: GhostProfile, edit: (GhostProfile) -> Unit) {
    val auto = listOf(stringResource(R.string.ghost_auto))
    when (part) {
        ManualPart.POWER -> {
            GroupLabel(stringResource(R.string.ghost_cores))
            SegmentedControl(CORE_CHOICES.map { it.toString() }, CORE_CHOICES.indexOf(draft.cores), {
                edit(draft.copy(cores = CORE_CHOICES[it], preset = ""))
            }, ltr = true)
            GroupLabel(stringResource(R.string.ghost_memory_gb))
            val memory = GhostProfile.MEMORY
            SegmentedControl(memory.map { trimmed(it) }, memory.indexOf(draft.memory), {
                edit(draft.copy(memory = memory[it], preset = ""))
            }, ltr = true)
        }
        ManualPart.SCREEN -> {
            val desktop = GhostPresets.isDesktop(draft.platform)
            val screens = if (desktop) DESKTOP_SCREENS else PHONE_SCREENS
            val picked = screens.indexOfFirst { it.width == draft.width && it.height == draft.height }
            SegmentedControl(screens.map { "${it.width}×${it.height}" }, picked, {
                val screen = screens[it]
                edit(draft.copy(width = screen.width, height = screen.height, ratio = screen.ratio, preset = ""))
            }, ltr = true)
        }
        ManualPart.GPU -> SegmentedControl(auto, if (draft.gpu.isEmpty()) 0 else -1, {
            edit(draft.copy(gpu = "", preset = ""))
        })
        else -> {
            val standard = if (draft.platform.isEmpty()) "" else GhostPresets.agentFor(draft.platform) ?: GhostHints.PHONE_AGENT
            SegmentedControl(auto, if (draft.agent == standard) 0 else -1, { edit(draft.copy(agent = standard, preset = "")) })
        }
    }
}

@Composable
internal fun ManualFields(part: ManualPart, draft: GhostProfile, edit: (GhostProfile) -> Unit) {
    val manual: (GhostProfile) -> Unit = { edit(it.copy(preset = "")) }
    HubRows {
        when (part) {
            ManualPart.POWER -> {
                NumberRow(AppIcon.GAUGE, R.string.ghost_cores_exact, draft.cores, 2) { manual(draft.copy(cores = it)) }
            }
            ManualPart.SCREEN -> {
                NumberRow(AppIcon.WIDE, R.string.ghost_width, draft.width, 4) { manual(draft.copy(width = it)) }
                NumberRow(AppIcon.TALL, R.string.ghost_height, draft.height, 4) { manual(draft.copy(height = it)) }
                DecimalRow(AppIcon.ZOOM, R.string.ghost_ratio, draft.ratio) { manual(draft.copy(ratio = it)) }
            }
            ManualPart.GPU -> FieldRow(
                AppIcon.SERVER, stringResource(R.string.ghost_gpu), draft.gpu, { manual(draft.copy(gpu = it.take(GhostProfile.MAX_GPU))) },
                hint = stringResource(R.string.ghost_gpu_hint), divider = false,
            )
            else -> FieldRow(
                AppIcon.USER, stringResource(R.string.ghost_agent), draft.agent, { manual(draft.copy(agent = it.take(GhostProfile.MAX_AGENT))) },
                hint = stringResource(R.string.editor_custom_agent), divider = false,
            )
        }
    }
    if (part == ManualPart.POWER) {
        GroupLabel(stringResource(R.string.ghost_memory_gb))
        val memory = GhostProfile.MEMORY
        SegmentedControl(memory.map { trimmed(it) }, memory.indexOf(draft.memory), { manual(draft.copy(memory = memory[it])) }, ltr = true)
    }
    if (part == ManualPart.GPU) {
        AppText(stringResource(R.string.ghost_gpu_note), style = AppType.small, color = Theme.colors.textMuted)
    }
}

@Composable
private fun NumberRow(icon: AppIcon, label: Int, value: Int, digits: Int, onValue: (Int) -> Unit) {
    FieldRow(
        icon, stringResource(label), if (value > 0) value.toString() else "",
        { onValue(it.filter(Char::isDigit).take(digits).toIntOrNull() ?: 0) }, keyboardType = KeyboardType.Number,
    )
}

@Composable
private fun DecimalRow(icon: AppIcon, label: Int, value: Double, onValue: (Double) -> Unit) {
    var text by remember { mutableStateOf("") }
    val synced = (text.toDoubleOrNull() ?: 0.0) == value
    val shown = if (synced) text else if (value > 0.0) trimmed(value) else ""
    FieldRow(
        icon, stringResource(label), shown,
        { raw ->
            val clean = raw.replace(',', '.').filter { it.isDigit() || it == '.' }.take(5)
            text = clean
            onValue(clean.toDoubleOrNull() ?: 0.0)
        },
        divider = false, keyboardType = KeyboardType.Decimal,
    )
}
