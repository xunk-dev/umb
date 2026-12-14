package com.umbra.browser.cameraui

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
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.umbra.browser.R
import com.umbra.browser.camera.CameraKind
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.press

@Composable
fun CameraActions(ui: CameraUi) {
    val look = ui.state.look
    val entry = ui.state.entry
    val any = entry != null
    val video = entry?.kind == CameraKind.VIDEO
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
        Action(AppIcon.MIRROR, stringResource(R.string.camera_mirror_short), look.mirror, any, ui::toggleMirror)
        Action(AppIcon.RETRY, stringResource(R.string.camera_rotate_short), look.turn != 0, any, ui::rotate)
        Action(AppIcon.ZOOM, multiplier(look.zoom), look.zoom != 1f, any, ui::cycleZoom)
        Action(AppIcon.LOOP, stringResource(R.string.camera_repeat), look.loop && video, video, ui::toggleLoop)
        Action(AppIcon.GAUGE, multiplier(look.speed), look.speed != 1f, video, ui::cycleSpeed)
    }
}

@Composable
private fun Action(icon: AppIcon, label: String, active: Boolean, enabled: Boolean, onClick: () -> Unit) {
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
                .semantics { role = Role.Button }
                .press({ if (enabled) onClick() }),
            Alignment.Center,
        ) {
            AppAction(icon, ink)
        }
        AppText(label, style = AppType.small, color = colors.textMuted, maxLines = 1)
    }
}

@Composable
private fun AppAction(icon: AppIcon, ink: Color) {
    AppIconView(icon, ink, size = 24.dp)
}

private fun multiplier(value: Float): String = if (value % 1f == 0f) "${value.toInt()}x" else "${value}x"
