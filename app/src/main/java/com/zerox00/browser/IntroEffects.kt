package com.zerox00.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val REVEAL_REACH = 1.3f
private const val REVEAL_EDGE = 0.24f
private const val DEAL_FROM = 2.95f
private const val DEAL_STEP = 0.11f
private const val DEAL_LENGTH = 0.65f
private val DOCK_DROP = 90.dp
private val DEAL_DROP = 50.dp

internal fun Modifier.bodyReveal(unit: () -> Float, focus: (Size) -> Offset): Modifier = graphicsLayer {
    scaleX = Intro.unfurl()
    alpha = if (Intro.fill() > 0f) 1f else 0f
    compositingStrategy = if (Intro.fill() < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
}.drawWithContent {
    drawContent()
    val shown = Intro.fill()
    if (shown >= 1f) return@drawWithContent
    val radius = (shown * REVEAL_REACH * unit()).coerceAtLeast(1f)
    val solid = ((radius - REVEAL_EDGE * unit()) / radius).coerceAtLeast(0f)
    val brush = Brush.radialGradient(solid to Color.Black, 1f to Color.Transparent, center = focus(size), radius = radius)
    drawRect(brush, blendMode = BlendMode.DstIn)
}

internal fun Modifier.introRise(): Modifier = graphicsLayer {
    val shown = Intro.ease(3.6f, 4.1f)
    alpha = shown
    translationY = (1f - shown) * DOCK_DROP.toPx()
}

private fun settle(x: Float): Float =
    if (x >= 1f) 1f else 1f - kotlin.math.exp(-6.5f * x) * cos(9.5f * x)

internal fun Modifier.cardRise(distance: () -> Float): Modifier = graphicsLayer {
    alpha = Intro.seg(2.55f, 2.7f)
    translationY = (1f - settle(Intro.seg(2.55f, 3.6f))) * distance()
}

internal fun Modifier.introDeal(index: Int): Modifier = graphicsLayer {
    if (!Intro.running) return@graphicsLayer
    val from = DEAL_FROM + (index % COLUMNS + index / COLUMNS).coerceAtMost(8) * DEAL_STEP
    val to = from + DEAL_LENGTH
    val left = 1f - Intro.ease(from, to)
    val turn = (1f - Intro.back(from, to)) * PI.toFloat() / 2f
    val pop = 1f + sin(PI.toFloat() * Intro.seg(from, to)) * 0.12f
    alpha = Intro.seg(from, from + DEAL_LENGTH * 0.3f)
    rotationY = (Math.toDegrees(turn.toDouble()).toFloat()).coerceIn(-30f, 89f)
    rotationZ = -20f * left
    translationY = left * DEAL_DROP.toPx()
    scaleX = pop
    scaleY = pop
    cameraDistance = 12f * density
}

@Composable
internal fun IntroSkip() {
    if (!Intro.running) return
    val source = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxSize().clickable(interactionSource = source, indication = null) { Intro.finish() })
}
