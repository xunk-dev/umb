package com.umbra.browser.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppColors
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.Theme
import kotlin.math.roundToInt

private val EDGE_MARGIN = 16.dp

private class MicLook(
    val fill: Color,
    val edge: Color,
    val edgeWidth: Dp,
    val halo: Dp,
    val icon: AppIcon,
    val tint: Color,
)

private fun lookOf(visual: MicVisual, colors: AppColors): MicLook = when (visual) {
    MicVisual.READY -> MicLook(colors.accent, colors.accentBright, 1.dp, 6.dp, AppIcon.MIC, colors.onAccent)
    MicVisual.RECORDING -> MicLook(colors.accent, colors.accentBright, 2.dp, 12.dp, AppIcon.MIC, colors.onAccent)
    MicVisual.SENT -> MicLook(colors.surfaceRaised, colors.accentBright, 1.dp, 0.dp, AppIcon.CHECK, colors.textPrimary)
    MicVisual.FAILED -> MicLook(colors.surface, colors.accentBright, 2.dp, 0.dp, AppIcon.CROSS, colors.accentBright)
}

@Composable
fun FloatingMicBody(
    visual: MicVisual,
    sizeDp: Int,
    alpha: Float,
    modifier: Modifier = Modifier,
    interaction: Modifier = Modifier,
    description: String = "",
    stateText: String = "",
) {
    val colors = Theme.colors
    val look = lookOf(visual, colors)
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .alpha(alpha)
            .drawBehind {
                if (look.halo > 0.dp) drawCircle(colors.accentGlow, radius = size.minDimension / 2f + look.halo.toPx())
            }
            .background(look.fill, AppShape.Round)
            .border(look.edgeWidth, look.edge, AppShape.Round)
            .then(interaction)
            .semantics {
                contentDescription = description
                stateDescription = stateText
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        AppIconView(look.icon, look.tint, size = (sizeDp * 4 / 9).dp)
    }
}

@Composable
fun FloatingMic(
    visual: MicVisual,
    sizeDp: Int,
    alpha: Float,
    fractionX: Float,
    fractionY: Float,
    onMoved: (Float, Float) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = "",
    stateText: String = "",
) {
    val density = LocalDensity.current
    val atEnd = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 0f else 1f
    val sizePx = with(density) { sizeDp.dp.toPx() }
    val marginPx = with(density) { EDGE_MARGIN.toPx() }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val frame = MicFrame(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), sizePx, marginPx)
        val rest = Offset(
            frame.pxX(MicPlacement.resolve(fractionX, atEnd)),
            frame.pxY(MicPlacement.resolve(fractionY, 1f)),
        )
        var drag by remember { mutableStateOf<Offset?>(null) }
        val at = drag ?: rest
        val gestures = Modifier.micGestures(
            onTap = onTap,
            onStart = { drag = rest },
            onDrag = { amount -> drag = drag?.let { frame.clamp(it + amount) } },
            onEnd = {
                drag?.let { onMoved(frame.fractionX(it.x), frame.fractionY(it.y)) }
                drag = null
            },
        )
        FloatingMicBody(
            visual = visual,
            sizeDp = sizeDp,
            alpha = alpha,
            modifier = Modifier.offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) },
            interaction = gestures,
            description = description,
            stateText = stateText,
        )
    }
}

@Composable
private fun Modifier.micGestures(
    onTap: () -> Unit,
    onStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onEnd: () -> Unit,
): Modifier {
    val tap by rememberUpdatedState(onTap)
    val start by rememberUpdatedState(onStart)
    val drag by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onEnd)
    return this
        .pointerInput(Unit) { detectTapGestures(onTap = { tap() }) }
        .pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { start() },
                onDragEnd = { end() },
                onDragCancel = { end() },
            ) { change, amount ->
                change.consume()
                drag(amount)
            }
        }
}

private class MicFrame(val width: Float, val height: Float, val size: Float, val margin: Float) {
    fun pxX(fraction: Float) = MicPlacement.toPx(fraction, width, size, margin)

    fun pxY(fraction: Float) = MicPlacement.toPx(fraction, height, size, margin)

    fun fractionX(px: Float) = MicPlacement.toFraction(px, width, size, margin)

    fun fractionY(px: Float) = MicPlacement.toFraction(px, height, size, margin)

    fun clamp(point: Offset): Offset = Offset(
        point.x.coerceIn(margin, maxOf(margin, width - size - margin)),
        point.y.coerceIn(margin, maxOf(margin, height - size - margin)),
    )
}
