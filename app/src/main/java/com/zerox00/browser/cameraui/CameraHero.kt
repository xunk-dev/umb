package com.zerox00.browser.cameraui

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.size
import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.camera.CameraEntry
import com.zerox00.browser.camera.CameraKind
import com.zerox00.browser.camera.CameraLook
import com.zerox00.browser.camera.CameraPreview
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.SmoothEase
import com.zerox00.browser.designsystem.components.dashedOutline
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press
import com.zerox00.browser.rememberKick

private val CARD_HEIGHT = 232.dp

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

private class Shot(val bitmap: Bitmap?, val turn: Int)

@Composable
private fun FilledHero(ui: CameraUi, entry: CameraEntry) {
    var draft by remember(entry.id, ui.state.look) { mutableStateOf<CameraLook?>(null) }
    val look = draft ?: ui.state.look
    val shot = key(entry.id) {
        produceState<Shot?>(null, look.turn) { value = Shot(ui.state.frame(entry, look.turn), look.turn) }.value
    }
    var loud by remember(entry.id) { mutableStateOf(false) }
    val video = if (entry.kind == CameraKind.VIDEO) ui.state.path(entry) else null
    Box(Modifier.fillMaxWidth().height(CARD_HEIGHT), Alignment.Center) {
        val touch = Modifier.previewTouch(look, { draft = it }, ui.state::adjust)
        PreviewCard(shot, video, look, loud, touch) { ui.about = true }
        if (video != null) SoundChip(loud, Modifier.align(Alignment.BottomEnd)) { loud = !loud }
    }
}

@Composable
private fun PreviewCard(shot: Shot?, video: String?, look: CameraLook, loud: Boolean, touch: Modifier, onAbout: () -> Unit) {
    val colors = Theme.colors
    val ratio by animateFloatAsState(CameraPreview.aspect(look.tall), tween(300, easing = SmoothEase), label = "shape")
    val size = Modifier.fillMaxHeight().aspectRatio(ratio, matchHeightConstraintsFirst = true)
    Box(size.clip(AppShape.Hero).background(colors.glassFill).border(1.dp, colors.glassBorderActive, AppShape.Hero).then(touch)) {
        val frame = shot?.bitmap
        MovingPicture(shot, video, look, loud)
        if (shot != null && frame == null) {
            AppText(stringResource(R.string.camera_preview_failed), Modifier.align(Alignment.Center).padding(16.dp), AppType.caption, colors.textMuted)
        }
        AboutButton(Modifier.align(Alignment.TopStart).padding(8.dp), onAbout)
    }
}

@Composable
private fun MovingPicture(shot: Shot?, video: String?, look: CameraLook, loud: Boolean) {
    val spin by rememberKick(if (video != null) look.turn else shot?.turn, -90f)
    val flip by rememberKick(look.mirror, -2f)
    val motion = Modifier.fillMaxSize().graphicsLayer {
        rotationZ = spin
        scaleX = 1f + flip
    }
    Box(motion) {
        shot?.bitmap?.let { Still(it, look) }
        if (video != null) key(video) { VideoPreview(video, look, loud, Modifier.fillMaxSize()) }
    }
}

@Composable
private fun Still(frame: Bitmap, look: CameraLook) {
    Image(
        bitmap = frame.asImageBitmap(),
        contentDescription = stringResource(R.string.camera_preview_title),
        modifier = Modifier.fillMaxSize().graphicsLayer {
            scaleX = look.zoom * (if (look.mirror) -1f else 1f)
            scaleY = look.zoom
            translationX = look.panX * size.width
            translationY = look.panY * size.height
        },
        contentScale = ContentScale.Crop,
    )
}

@Composable
private fun AboutButton(modifier: Modifier, onClick: () -> Unit) {
    val label = stringResource(R.string.camera_preview_title)
    Box(
        modifier.size(48.dp).background(Color(0xCC000000), AppShape.Round)
            .semantics { contentDescription = label }.press(onClick),
        Alignment.Center,
    ) {
        AppText("i", style = AppType.heading, color = Color.White)
    }
}

@Composable
private fun SoundChip(loud: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val text = if (loud) R.string.camera_sound_off else R.string.camera_sound_on
    Box(modifier.height(40.dp).press(onClick), Alignment.Center) {
        AppText(
            stringResource(text),
            Modifier.background(Color(0xCC000000), AppShape.Pill).padding(horizontal = 12.dp, vertical = 6.dp),
            AppType.small,
            Color.White,
            maxLines = 1,
        )
    }
}
