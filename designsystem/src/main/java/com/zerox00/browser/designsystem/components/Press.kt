package com.zerox00.browser.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import kotlinx.coroutines.flow.collectLatest

val SmoothEase = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
val SpringyEase = CubicBezierEasing(0.3f, 1.6f, 0.5f, 1f)

@Composable
fun bounceScale(source: MutableInteractionSource, depth: Float = 0.85f): State<Float> {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(source) {
        source.interactions.collectLatest {
            when (it) {
                is PressInteraction.Press -> scale.animateTo(0.94f, tween(80))
                is PressInteraction.Release -> {
                    scale.snapTo(depth)
                    scale.animateTo(1f, tween(380, easing = SpringyEase))
                }
                is PressInteraction.Cancel -> scale.animateTo(1f, tween(160))
            }
        }
    }
    return scale.asState()
}

fun Modifier.bounced(scale: State<Float>): Modifier = graphicsLayer {
    scaleX = scale.value
    scaleY = scale.value
}

@Composable
fun SwapIcon(icon: AppIcon, tint: Color, size: Dp) {
    AnimatedContent(
        targetState = icon,
        transitionSpec = { (scaleIn(tween(240), 0f) + fadeIn(tween(240))) togetherWith fadeOut(tween(0)) },
        label = "swapIcon",
    ) { shown -> AppIconView(shown, tint, size = size) }
}
