package com.zerox00.browser

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.DeviceArtKind
import com.zerox00.browser.designsystem.components.DeviceTile
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.SegmentedControl
import com.zerox00.browser.designsystem.components.TileGrid
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.ghost.GhostPresets
import com.zerox00.browser.ghost.GhostProfile

private val PLATFORMS = listOf(
    Triple("", R.string.ghost_platform_real, DeviceArtKind.PHONE),
    Triple("Win32", R.string.ghost_platform_windows, DeviceArtKind.LAPTOP),
    Triple("MacIntel", R.string.ghost_platform_mac, DeviceArtKind.MAC),
    Triple("Linux x86_64", R.string.ghost_platform_linux, DeviceArtKind.LINUX),
    Triple("Linux armv81", R.string.ghost_platform_android, DeviceArtKind.PHONE),
)

@Composable
internal fun ManualSheet(part: ManualPart, profile: GhostProfile, apply: (GhostProfile) -> Unit, onClose: () -> Unit) {
    var draft by remember(part) { mutableStateOf(profile) }
    val split = part == ManualPart.POWER || part == ManualPart.SCREEN || part == ManualPart.GPU || part == ManualPart.BROWSER
    var mode by remember(part) { mutableIntStateOf(0) }
    BottomSheet(onClose, footer = { SaveActions(onClose) { apply(draft) } }) {
        AppText(stringResource(part.title), style = AppType.heading)
        if (split) {
            val options = listOf(stringResource(R.string.ghost_mode_ready), stringResource(R.string.ghost_preset_manual))
            SegmentedControl(options, mode, { mode = it })
        }
        val edit: (GhostProfile) -> Unit = { draft = it }
        when {
            part == ManualPart.NAME -> NameField(draft, edit)
            part == ManualPart.PLATFORM -> PlatformPick(draft, edit)
            mode == 0 -> ReadyChoices(part, draft, edit)
            else -> ManualFields(part, draft, edit)
        }
        GhostWarnings(draft)
    }
}

@Composable
private fun SaveActions(onClose: () -> Unit, onSave: () -> Unit) {
    val close = LocalSheetClose.current
    HubButton(stringResource(R.string.ghost_save), {
        close {
            onSave()
            onClose()
        }
    }, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
    HubButton(stringResource(R.string.editor_cancel), { close(onClose) }, Modifier.fillMaxWidth(), primary = false, icon = AppIcon.CROSS)
}

@Composable
private fun PlatformPick(draft: GhostProfile, edit: (GhostProfile) -> Unit) {
    TileGrid(PLATFORMS, columns = 3, gap = 6.dp) { (value, label, art), modifier ->
        DeviceTile(art, stringResource(label), draft.platform == value, {
            edit(GhostPresets.retarget(draft, value))
        }, modifier, artWidth = 44.dp)
    }
}
