package com.zerox00.browser

import android.os.Build
import android.view.WindowManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

internal object CapsuleIcon {
    const val OFF = "M9 15l-2 2a3.5 3.5 0 01-5-5l3-3M15 9l2-2a3.5 3.5 0 015 5l-3 3M8 3v3M3 8h3M16 21v-3M21 16h-3"
    const val MIC = "M12 3a3 3 0 00-3 3v5a3 3 0 006 0V6a3 3 0 00-3-3zM5 11a7 7 0 0014 0M12 18v3"
    const val TRASH = "M4 7h16M9 7V4h6v3M6 7l1 14h10l1-14M10 11v6M14 11v6"
    const val BROOM = "M14 3l-4 8M7 11h8l3 10H4zM9 21l1-4M14 21l-1-4"
    const val PEN = "M4 20l1-5L16 4l4 4L9 19zM13 7l4 4"
    const val SHIELD = "M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6zM8.5 12l2.5 2.5 4.5-5"
    const val SWAP = "M4 8h14l-4-4M20 16H6l4 4"
}

private val Panel = Color(0xFF19181C)
private val Danger = Color(0xFFFF4358)
private const val TRACE_LENGTH = 72f
private const val RISE_MS = 300
private const val TRACE_MS = 350

@Composable
private fun Badge(path: String, size: Dp, traced: () -> Float = { 1f }) {
    val shape = PathParser().parsePathString(path).toPath()
    Box(Modifier.size(size).ping(traced).clip(CircleShape).background(Danger.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size / 2)) {
            val k = this.size.width / 24f
            scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                val left = TRACE_LENGTH * (1f - traced())
                val dash = if (left > 0f) PathEffect.dashPathEffect(floatArrayOf(TRACE_LENGTH, TRACE_LENGTH), left) else null
                drawPath(shape, Danger, style = Stroke(width = 1.7f, cap = StrokeCap.Round, pathEffect = dash))
            }
        }
    }
}

private fun Modifier.ping(progress: () -> Float): Modifier = drawBehind {
    val t = progress()
    if (t < 1f) {
        drawCircle(Danger.copy(alpha = 0.6f * (1f - t)), size.minDimension / 2f * (1f + 0.35f * t), style = Stroke(1.5.dp.toPx()))
    }
}

@Composable
private fun Pill(text: String, filled: Boolean, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val round = RoundedCornerShape(26.dp)
    Box(
        modifier.heightIn(min = 48.dp).clip(round)
            .background(if (filled) Color(0xFFC8102E).copy(alpha = if (enabled) 1f else 0.4f) else Color.Transparent)
            .border(1.dp, Color(0xFF4A474E), round)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { AppText(text, color = Color.White) }
}

@Composable
internal fun CapsuleBanner(
    path: String,
    title: String,
    action: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    visible: Boolean = true,
    onClose: (() -> Unit)? = null,
    ghost: Boolean = false,
    onAction: () -> Unit,
) {
    val state = rememberCapsuleState(visible)
    if (!state.present) return
    Row(
        modifier.fillMaxWidth().padding(12.dp).then(if (ghost) Modifier.alarmDrop(state, Panel, Danger) else Modifier.capsuleDrop(state, Panel, Danger)).padding(10.dp)
            .graphicsLayer { alpha = state.reveal },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (ghost) SleepingGhost() else Badge(path, 42.dp) { state.reveal }
        AppText(if (ghost) decrypt(title, state.reveal) else title, Modifier.weight(1f), AppType.small, Color.White, maxLines = 3)
        Pill(action, true, Modifier, enabled) { if (visible) onAction() }
        if (onClose != null) BannerClose { if (visible) onClose() }
    }
}

@Composable
private fun BannerClose(onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) { AppText("✕", color = Color.White) }
}

@Composable
internal fun CapsuleConfirm(path: String, title: String, body: String, yes: String, onYes: () -> Unit, onNo: () -> Unit) {
    val motion = rememberMotionAllowed()
    val animate = remember { motion }
    Dialog(onDismissRequest = onNo, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        OwnDialogMotion()
        if (path == CapsuleIcon.SHIELD) BlurBehind()
        val rise = rememberRise(animate, RISE_MS)
        val trace = rememberRise(animate, TRACE_MS)
        val guard = path == CapsuleIcon.SHIELD
        var finger by remember { mutableStateOf<Offset?>(null) }
        Box(
            Modifier.fillMaxSize().drawBehind { drawRect(Palette.Scrim, alpha = rise()) }.clickable(onClick = onNo).pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) finger = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull()?.position
                }
            },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                Modifier.fillMaxWidth().capsuleRise(rise),
                verticalArrangement = Arrangement.spacedBy((-60).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            if (guard) PeekingGhost { finger }
            ConfirmSheet(Modifier.fillMaxWidth()) {
                if (guard) ParticleShield(trace) else Badge(path, 84.dp, trace)
                AppText(title, color = Color.White, maxLines = 3)
                AppText(body, style = AppType.small, color = Theme.colors.textSecondary, maxLines = 8)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill(yes, true, Modifier.weight(1f), onClick = onYes)
                    Pill(stringResource(R.string.accounts_paste_cancel), false, Modifier.weight(1f), onClick = onNo)
                }
            }
            }
        }
    }
}

@Composable
private fun OwnDialogMotion() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        window?.setDimAmount(0f)
        window?.setWindowAnimations(0)
    }
}

@Composable
private fun BlurBehind() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val radius = with(LocalDensity.current) { 20.dp.roundToPx() }
    SideEffect {
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        window.attributes = window.attributes.apply { blurBehindRadius = radius }
    }
}

@Composable
private fun ConfirmSheet(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val round = RoundedCornerShape(34.dp)
    Column(
        modifier.padding(16.dp).clip(round).background(Panel)
            .border(1.dp, Danger.copy(alpha = 0.45f), round)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}
