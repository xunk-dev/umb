package com.umbra.browser

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.BackHeader
import com.umbra.browser.designsystem.components.DeviceArtKind
import com.umbra.browser.designsystem.components.DeviceTile
import com.umbra.browser.designsystem.components.FieldRow
import com.umbra.browser.designsystem.components.GroupLabel
import com.umbra.browser.designsystem.components.HubButton
import com.umbra.browser.designsystem.components.HubRow
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.components.SegmentedControl
import com.umbra.browser.designsystem.components.TileGrid
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.ghost.GhostPresets
import com.umbra.browser.ghost.GhostProfile

private val PLATFORMS = listOf(
    Triple("", R.string.ghost_platform_real, DeviceArtKind.PHONE),
    Triple("Win32", R.string.ghost_platform_windows, DeviceArtKind.LAPTOP),
    Triple("MacIntel", R.string.ghost_platform_mac, DeviceArtKind.MAC),
    Triple("Linux x86_64", R.string.ghost_platform_linux, DeviceArtKind.LINUX),
    Triple("Linux armv81", R.string.ghost_platform_android, DeviceArtKind.PHONE),
)
private val CORE_CHOICES = listOf(4, 8, 12, 16)

@Composable
fun GhostManual(onBack: () -> Unit) {
    val editor = rememberGhostEditor()
    val profile = editor.profile
    val manual: (GhostProfile) -> Unit = { editor.change(it.copy(preset = "")) }
    BackHeader(stringResource(R.string.ghost_manual_title), stringResource(R.string.common_back), onBack)
    if (profile.preset.isNotEmpty()) {
        HubRows { HubRow(AppIcon.EDIT, stringResource(R.string.ghost_preset_keep), divider = false, onClick = { manual(profile) }) }
    }
    HubRows {
        FieldRow(
            AppIcon.FILE, stringResource(R.string.ghost_name), profile.name, { editor.change(profile.copy(name = it.take(GhostProfile.MAX_NAME))) },
            hint = stringResource(R.string.ghost_name_hint), divider = false, ltr = false,
        )
    }
    GroupLabel(stringResource(R.string.ghost_platform))
    TileGrid(PLATFORMS, columns = 5, gap = 6.dp) { (value, label, art), modifier ->
        DeviceTile(art, stringResource(label), profile.platform == value, { manual(GhostPresets.retarget(profile, value)) }, modifier, artWidth = 44.dp)
    }
    HardwareControls(profile, manual)
    ScreenControls(profile, manual)
    IdentityControls(profile, manual)
    GhostWarnings(profile)
    AppText(stringResource(R.string.ghost_apply), style = AppType.small, color = Theme.colors.textMuted)
    HubButton(stringResource(R.string.common_done), onBack, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
}

@Composable
private fun HardwareControls(profile: GhostProfile, manual: (GhostProfile) -> Unit) {
    GroupLabel(stringResource(R.string.ghost_cores))
    SegmentedControl(CORE_CHOICES.map { it.toString() }, CORE_CHOICES.indexOf(profile.cores), { manual(profile.copy(cores = CORE_CHOICES[it])) }, ltr = true)
    HubRows {
        FieldRow(
            AppIcon.GAUGE, stringResource(R.string.ghost_cores_exact), if (profile.cores > 0) profile.cores.toString() else "",
            { manual(profile.copy(cores = it.filter(Char::isDigit).take(2).toIntOrNull() ?: 0)) },
            divider = false, keyboardType = KeyboardType.Number,
        )
    }
    GroupLabel(stringResource(R.string.ghost_memory_gb))
    val memory = GhostProfile.MEMORY
    SegmentedControl(memory.map { trimmed(it) }, memory.indexOf(profile.memory), { manual(profile.copy(memory = memory[it])) }, ltr = true)
}

@Composable
private fun ScreenControls(profile: GhostProfile, manual: (GhostProfile) -> Unit) {
    GroupLabel(stringResource(R.string.ghost_screen))
    HubRows {
        FieldRow(
            AppIcon.WIDE, stringResource(R.string.ghost_width), if (profile.width > 0) profile.width.toString() else "",
            { manual(profile.copy(width = it.filter(Char::isDigit).take(4).toIntOrNull() ?: 0)) }, keyboardType = KeyboardType.Number,
        )
        FieldRow(
            AppIcon.TALL, stringResource(R.string.ghost_height), if (profile.height > 0) profile.height.toString() else "",
            { manual(profile.copy(height = it.filter(Char::isDigit).take(4).toIntOrNull() ?: 0)) }, keyboardType = KeyboardType.Number,
        )
        DecimalFieldRow(AppIcon.ZOOM, stringResource(R.string.ghost_ratio), profile.ratio) { manual(profile.copy(ratio = it)) }
    }
}

@Composable
private fun IdentityControls(profile: GhostProfile, manual: (GhostProfile) -> Unit) {
    val desktop = GhostPresets.isDesktop(profile.platform)
    HubRows {
        FieldRow(
            AppIcon.USER, stringResource(R.string.ghost_agent), profile.agent, { manual(profile.copy(agent = it.take(GhostProfile.MAX_AGENT))) },
            hint = stringResource(R.string.editor_custom_agent), divider = desktop,
        )
        if (desktop) {
            FieldRow(
                AppIcon.SERVER, stringResource(R.string.ghost_gpu), profile.gpu, { manual(profile.copy(gpu = it.take(GhostProfile.MAX_GPU))) },
                hint = stringResource(R.string.ghost_gpu_hint), divider = false,
            )
        }
    }
    if (desktop) AppText(stringResource(R.string.ghost_gpu_note), style = AppType.small, color = Theme.colors.textMuted)
}

@Composable
private fun DecimalFieldRow(icon: AppIcon, label: String, value: Double, onValue: (Double) -> Unit) {
    var text by remember { mutableStateOf("") }
    val synced = (text.toDoubleOrNull() ?: 0.0) == value
    val shown = if (synced) text else if (value > 0.0) trimmed(value) else ""
    FieldRow(
        icon, label, shown,
        { raw ->
            val clean = raw.replace(',', '.').filter { it.isDigit() || it == '.' }.take(5)
            text = clean
            onValue(clean.toDoubleOrNull() ?: 0.0)
        },
        divider = false, keyboardType = KeyboardType.Decimal,
    )
}
