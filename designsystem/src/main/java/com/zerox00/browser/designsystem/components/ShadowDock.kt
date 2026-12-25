package com.zerox00.browser.designsystem.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Palette
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val DURATION = 320

@Composable
fun ShadowDock(
    items: List<DockItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val position = remember { Animatable(selected.toFloat()) }
    val progress = remember { Animatable(1f) }
    val tail = remember { Animatable(selected.toFloat()) }
    val motion = rememberMotionAllowed()
    LaunchedEffect(selected) {
        if (motion) tail.animateTo(selected.toFloat(), tween(240, 80, FastOutSlowInEasing)) else tail.snapTo(selected.toFloat())
    }
    LaunchedEffect(selected) {
        if (position.targetValue == selected.toFloat() && !position.isRunning) return@LaunchedEffect
        coroutineScope {
            launch {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(DURATION, easing = LinearEasing))
            }
            position.animateTo(selected.toFloat(), tween(if (motion) 200 else 0, easing = LinearOutSlowInEasing))
        }
    }
    val glow = rememberDockGlow(selected)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(modifier.fillMaxWidth().height(120.dp)) {
        Canvas(Modifier.matchParentSize()) {
            fun center(slot: Float): Float {
                val x = size.width * (slot + 0.5f) / items.size
                return if (rtl) size.width - x else x
            }
            val glowX = center(position.value)
            dockBody(glowX)
            shadowBody(center(tail.value), glowX)
            dockGlow(center(selected.toFloat()), glow.value)
            items.forEachIndexed { index, item ->
                val color = if (index == selected) Palette.DockActive else Palette.DockIdle
                dockIcon(item, center(index.toFloat()), color)
            }
            shadowEyes(glowX, progress.value)
        }
        DockTargets(items, selected, onSelect, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun rememberDockGlow(selected: Int): State<Float> {
    val glow = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        glow.snapTo(0f)
        glow.animateTo(1f, tween(350, easing = SmoothEase))
    }
    return glow.asState()
}

@Composable
private fun DockTargets(
    items: List<DockItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
) {
    val view = LocalView.current
    Row(modifier.fillMaxWidth().height(82.dp)) {
        items.forEachIndexed { index, item ->
            val tap = {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onSelect(index)
            }
            DockSlot(item, index == selected, tap, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DockSlot(item: DockItem, active: Boolean, onTap: () -> Unit, modifier: Modifier) {
    Box(
        modifier.fillMaxHeight().selectable(
            selected = active,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Tab,
            onClick = onTap,
        ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val weight = if (active) FontWeight.SemiBold else FontWeight.Normal
        AppText(
            text = item.label,
            modifier = Modifier.padding(bottom = 10.dp),
            style = AppType.tab.copy(fontWeight = weight),
            color = if (active) Palette.White else Palette.DockIdle,
            maxLines = 1,
        )
        item.badge?.let { DockBadge(it) }
    }
}

@Composable
private fun DockBadge(text: String) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(Modifier.fillMaxSize()) {
            CountBadge(text, Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 24.dp))
        }
    }
}
