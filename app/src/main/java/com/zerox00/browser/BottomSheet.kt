package com.zerox00.browser

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.SmoothEase
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.components.sheetRim
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.designsystem.theme.Theme
import kotlinx.coroutines.launch

private const val ENTER_MS = 220
private const val EXIT_MS = 180
private const val DISMISS_SHARE = 0.25f
private const val DISMISS_VELOCITY = 1200f

val LocalSheetClose = compositionLocalOf<(() -> Unit) -> Unit> { { it() } }

@Composable
fun BottomSheet(
    onDismiss: () -> Unit,
    side: Dp = 16.dp,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = rememberMotionAllowed()
    val scope = rememberCoroutineScope()
    val enter = remember { Animatable(if (motion) 1f else 0f) }
    var closing by remember { mutableStateOf(false) }
    val close: (() -> Unit) -> Unit = { action ->
        if (!closing) {
            closing = true
            scope.launch {
                if (motion) enter.animateTo(1f, tween(EXIT_MS, easing = SmoothEase))
                action()
                closing = false
                enter.animateTo(0f, tween(ENTER_MS, easing = SmoothEase))
            }
        }
    }
    LaunchedEffect(Unit) { enter.animateTo(0f, tween(ENTER_MS, easing = SmoothEase)) }
    BackHandler { close(onDismiss) }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Palette.Scrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close(onDismiss) },
    ) {
        CompositionLocalProvider(LocalSheetClose provides close) {
            val place = Modifier.align(Alignment.BottomCenter).heightIn(max = maxHeight * 0.94f)
            SheetBody(place, { enter.value }, onDismiss, side, footer, content)
        }
    }
}

@Composable
private fun SheetBody(
    modifier: Modifier,
    hidden: () -> Float,
    onDismiss: () -> Unit,
    side: Dp,
    footer: (@Composable ColumnScope.() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Theme.colors
    var drag by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableIntStateOf(0) }
    Column(
        modifier
            .fillMaxWidth()
            .imePadding()
            .onSizeChanged { height = it.height }
            .graphicsLayer { translationY = hidden() * size.height + drag }
            .clip(AppShape.Sheet)
            .background(colors.surfaceRaised)
            .sheetRim(colors.outline)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DragHandle({ drag = (drag + it).coerceAtLeast(0f) }) { velocity ->
            val away = drag > height * DISMISS_SHARE || velocity > DISMISS_VELOCITY
            animate(drag, if (away) height.toFloat() else 0f) { value, _ -> drag = value }
            if (away) onDismiss()
            drag = 0f
        }
        SheetScroll(side, content)
        if (footer != null) SheetFooter(side, footer)
    }
}

@Composable
private fun ColumnScope.SheetScroll(side: Dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = side, end = side, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

@Composable
private fun SheetFooter(side: Dp, footer: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(start = side, end = side, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = footer,
    )
}

@Composable
private fun DragHandle(onDrag: (Float) -> Unit, onRelease: suspend (Float) -> Unit) {
    val drag by rememberUpdatedState(onDrag)
    val release by rememberUpdatedState(onRelease)
    Box(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .draggable(
                state = rememberDraggableState { drag(it) },
                orientation = Orientation.Vertical,
                onDragStopped = { velocity -> release(velocity) },
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        val color = Theme.colors.textMuted.copy(alpha = 0.45f)
        Box(Modifier.padding(top = 10.dp).width(40.dp).height(4.dp).background(color, AppShape.Pill))
    }
}
