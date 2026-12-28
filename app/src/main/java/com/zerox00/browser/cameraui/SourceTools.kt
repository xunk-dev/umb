package com.zerox00.browser.cameraui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.camera.CameraEntry
import com.zerox00.browser.camera.CameraKind
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.PillButton
import com.zerox00.browser.designsystem.components.PillStyle
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press
import java.util.Locale

@Composable
fun SourceTools(ui: CameraUi, entry: CameraEntry) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            SourceName(ui, entry, Modifier.weight(1f))
            RoundTool(AppIcon.EDIT, stringResource(R.string.camera_edit), false) { ui.editing = entry.id }
            RoundTool(AppIcon.SETTINGS, stringResource(R.string.camera_tools), open) { open = !open }
        }
        AnimatedVisibility(open) {
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
                CameraActions(ui)
                ShapeRow(ui)
            }
        }
    }
}

@Composable
private fun SourceName(ui: CameraUi, entry: CameraEntry, modifier: Modifier) {
    val kind = stringResource(if (entry.kind == CameraKind.VIDEO) R.string.camera_kind_video else R.string.camera_kind_image)
    val length = key(entry.id) { produceState(0L) { value = ui.state.duration(entry) }.value }
    val info = if (length > 0L) kind + " · " + clock(length) else kind
    Column(modifier) {
        AppText(entry.name.ifBlank { kind }, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
        AppText(info, style = AppType.small, color = Theme.colors.textMuted, maxLines = 1)
    }
}

@Composable
private fun RoundTool(icon: AppIcon, label: String, active: Boolean, onClick: () -> Unit) {
    val colors = Theme.colors
    val fill = if (active) colors.accent else colors.glassFillActive
    val ink = if (active) colors.onAccent else colors.textPrimary
    Box(
        Modifier.size(48.dp).background(fill, AppShape.Round).semantics { contentDescription = label }.press(onClick),
        Alignment.Center,
    ) {
        AppIconView(icon, ink, size = 20.dp)
    }
}

@Composable
private fun ShapeRow(ui: CameraUi) {
    val tall = ui.state.look.tall
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        val wide = if (tall) PillStyle.Primary else PillStyle.Light
        val high = if (tall) PillStyle.Light else PillStyle.Primary
        PillButton(stringResource(R.string.camera_preview_wide), { ui.shape(false) }, Modifier.weight(1f), wide, AppIcon.WIDE)
        PillButton(stringResource(R.string.camera_preview_tall), { ui.shape(true) }, Modifier.weight(1f), high, AppIcon.TALL)
    }
}

private fun clock(ms: Long): String {
    val seconds = ms / 1000L
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L)
}
