package com.zerox00.browser.cameraui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.camera.CameraKind
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press

@Composable
fun CameraActions(ui: CameraUi) {
    val entry = ui.state.entry
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
        ActionRow(ui)
        val note = when {
            entry == null -> R.string.camera_actions_empty
            entry.kind != CameraKind.VIDEO -> R.string.camera_actions_image
            else -> null
        }
        if (note != null) AppText(stringResource(note), style = AppType.small, color = Theme.colors.textMuted)
    }
}

@Composable
private fun ActionRow(ui: CameraUi) {
    val look = ui.state.look
    val entry = ui.state.entry
    val any = entry != null
    val video = entry?.kind == CameraKind.VIDEO
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
        Action(stringResource(R.string.camera_mirror_short), look.mirror, any, ui::toggleMirror) { AppIconView(AppIcon.MIRROR, it, size = 24.dp) }
        Action(stringResource(R.string.camera_rotate_short), look.turn != 0, any, ui::rotate) { AppIconView(AppIcon.ROTATE, it, size = 24.dp) }
        Action(stringResource(R.string.camera_zoom_short), look.zoom != 1f, any, ui::cycleZoom) { Value(multiplier(look.zoom), it) }
        Action(stringResource(R.string.camera_repeat), look.loop && video, video, ui::toggleLoop) { AppIconView(AppIcon.LOOP, it, size = 24.dp) }
        Action(stringResource(R.string.camera_speed_short), look.speed != 1f, video, ui::cycleSpeed) { Value(multiplier(look.speed), it) }
    }
}

@Composable
private fun Value(text: String, ink: Color) {
    AppText(text, style = AppType.label, color = ink, maxLines = 1)
}

@Composable
private fun Action(label: String, active: Boolean, enabled: Boolean, onClick: () -> Unit, face: @Composable (Color) -> Unit) {
    val colors = Theme.colors
    val fill = if (active) colors.accent.copy(alpha = 0.18f) else colors.glassFill
    val line = if (active) colors.accentLine else colors.glassBorder
    val ink = if (active) colors.accentBright else colors.textSecondary
    Column(
        Modifier.alpha(if (enabled) 1f else 0.4f),
        Arrangement.spacedBy(8.dp),
        Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(58.dp)
                .background(fill, AppShape.Round)
                .border(1.dp, line, AppShape.Round)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = label
                    if (!enabled) disabled()
                }
                .press({ if (enabled) onClick() }),
            Alignment.Center,
        ) {
            face(ink)
        }
        AppText(label, style = AppType.small, color = colors.textMuted, maxLines = 1)
    }
}

private fun multiplier(value: Float): String = if (value % 1f == 0f) "${value.toInt()}x" else "${value}x"
