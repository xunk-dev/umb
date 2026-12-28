package com.zerox00.browser.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import kotlinx.coroutines.launch

@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<AppIcon> = emptyList(),
    ltr: Boolean = false,
    stretch: Boolean = false,
) {
    val colors = Theme.colors
    val direction = if (ltr) LayoutDirection.Ltr else LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Row(
            modifier
                .fillMaxWidth()
                .clip(AppShape.Track)
                .background(colors.background, AppShape.Track)
                .padding(4.dp)
                .then(if (stretch) Modifier.stretchThumb(selected, options.size, colors.accent) else Modifier),
        ) {
            options.forEachIndexed { index, text ->
                Segment(text, icons.getOrNull(index), index == selected, !stretch, { onSelect(index) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Segment(text: String, icon: AppIcon?, active: Boolean, filled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = Theme.colors
    val fill = if (active && filled) colors.accent else Color.Transparent
    val ink by animateColorAsState(if (active) colors.onAccent else colors.textMuted, tween(340), label = "segmentInk")
    Box(
        modifier
            .height(44.dp)
            .clip(AppShape.Segment)
            .background(fill, AppShape.Segment)
            .selectable(
                selected = active,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AppText(text, style = AppType.label, color = ink, maxLines = 1)
            icon?.let { AppIconView(it, ink, size = 18.dp) }
        }
    }
}

@Composable
private fun Modifier.stretchThumb(selected: Int, count: Int, color: Color): Modifier {
    val lead = remember { Animatable(selected.toFloat()) }
    val trail = remember { Animatable(selected.toFloat()) }
    LaunchedEffect(selected) {
        launch { lead.animateTo(selected.toFloat(), tween(170, easing = SmoothEase)) }
        trail.animateTo(selected.toFloat(), tween(170, delayMillis = 170, easing = SmoothEase))
    }
    return drawBehind {
        val slot = size.width / count
        val left = minOf(lead.value, trail.value) * slot
        val width = (maxOf(lead.value, trail.value) + 1f) * slot - left
        val x = if (layoutDirection == LayoutDirection.Rtl) size.width - left - width else left
        val outline = AppShape.Segment.createOutline(Size(width, size.height), layoutDirection, this)
        translate(left = x) { drawOutline(outline, color) }
    }
}
