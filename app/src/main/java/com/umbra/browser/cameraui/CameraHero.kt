package com.umbra.browser.cameraui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umbra.browser.R
import com.umbra.browser.camera.CameraEntry
import com.umbra.browser.camera.CameraKind
import com.umbra.browser.camera.CameraLook
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.dashedOutline
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.press
import java.util.Locale

private val CARD_HEIGHT = 176.dp
private val TALL_WIDTH = 132.dp

@Composable
fun CameraHero(ui: CameraUi, modifier: Modifier = Modifier) {
    val entry = ui.state.entry
    Column(modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (entry == null) EmptyHero(ui::add) else FilledHero(ui, entry)
    }
}

@Composable
private fun EmptyHero(onAdd: () -> Unit) {
    val muted = Theme.colors.textMuted
    Column(
        Modifier.fillMaxWidth().height(CARD_HEIGHT).dashedOutline(muted.copy(alpha = 0.4f), 28.dp).press(onAdd),
        Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        AppIconView(AppIcon.CAMERA, muted, size = 28.dp)
        AppText(stringResource(R.string.camera_drop), color = Theme.colors.textSecondary)
    }
}

@Composable
private fun FilledHero(ui: CameraUi, entry: CameraEntry) {
    val look = ui.state.look
    val frame by produceState<Bitmap?>(null, entry.id, look.turn) { value = ui.state.frame(entry, look.turn) }
    Box(Modifier.fillMaxWidth().height(CARD_HEIGHT), Alignment.Center) {
        PreviewCard(frame, ui.tall, look)
    }
    InfoRow(ui, entry)
}

@Composable
private fun PreviewCard(frame: Bitmap?, tall: Boolean, look: CameraLook) {
    val colors = Theme.colors
    val size = if (tall) Modifier.width(TALL_WIDTH).fillMaxHeight() else Modifier.fillMaxWidth().fillMaxHeight()
    Box(size.clip(AppShape.Hero).background(colors.glassFill).border(1.dp, colors.glassBorderActive, AppShape.Hero)) {
        if (frame == null) {
            AppText(stringResource(R.string.camera_preview_failed), Modifier.align(Alignment.Center).padding(16.dp), AppType.caption, colors.textMuted)
            return@Box
        }
        Image(
            bitmap = frame.asImageBitmap(),
            contentDescription = stringResource(R.string.camera_preview_title),
            modifier = Modifier.fillMaxWidth().fillMaxHeight().graphicsLayer {
                scaleX = look.zoom * (if (look.mirror) -1f else 1f)
                scaleY = look.zoom
            },
            contentScale = ContentScale.Crop,
        )
        if (!tall) SiteChip(Modifier.align(Alignment.TopStart).padding(14.dp))
    }
}

@Composable
private fun SiteChip(modifier: Modifier) {
    AppText(
        stringResource(R.string.camera_preview_title),
        modifier.background(Color(0x99000000), AppShape.Pill).padding(horizontal = 14.dp, vertical = 6.dp),
        AppType.small,
        Theme.colors.textSecondary,
        maxLines = 1,
    )
}

@Composable
private fun InfoRow(ui: CameraUi, entry: CameraEntry) {
    val kind = stringResource(if (entry.kind == CameraKind.VIDEO) R.string.camera_kind_video else R.string.camera_kind_image)
    val length by produceState(0L, entry.id) { value = ui.state.duration(entry) }
    val info = if (length > 0L) kind + " · " + clock(length) else kind
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShapeChip(stringResource(R.string.camera_preview_wide), !ui.tall) { ui.tall = false }
            ShapeChip(stringResource(R.string.camera_preview_tall), ui.tall) { ui.tall = true }
        }
        AppText(info, style = AppType.small, color = Theme.colors.textMuted, maxLines = 1)
    }
}

@Composable
private fun ShapeChip(text: String, active: Boolean, onClick: () -> Unit) {
    val colors = Theme.colors
    val fill = if (active) colors.accent.copy(alpha = 0.18f) else colors.glassFillActive
    val ink = if (active) colors.accentBright else colors.textSecondary
    Box(Modifier.height(32.dp).background(fill, AppShape.Pill).padding(horizontal = 14.dp).press(onClick), Alignment.Center) {
        AppText(text, style = AppType.small, color = ink, maxLines = 1)
    }
}

private fun clock(ms: Long): String {
    val seconds = ms / 1000L
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L)
}
