package com.zerox00.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private const val SLICES = 12
private const val SHIFT = 0.3f
private val PANEL_DROP = 90.dp

internal fun Modifier.introGlitch(top: Float, bottom: Float, amount: () -> Float): Modifier = drawWithContent {
    val strength = amount()
    if (strength <= 0.01f) {
        drawContent()
        return@drawWithContent
    }
    val from = size.height * top
    val step = size.height * (bottom - top) / SLICES
    repeat(SLICES) { index ->
        val shift = (Intro.noise(Intro.frame() * 17 + index) - 0.5f) * size.width * SHIFT * strength
        clipRect(-size.width, from + index * step, size.width * 2f, from + (index + 1) * step) {
            translate(left = shift) { this@drawWithContent.drawContent() }
        }
    }
}

internal fun Modifier.introRise(): Modifier = graphicsLayer {
    val shown = Intro.ease(1.9f, 2.5f)
    alpha = shown
    translationY = (1f - shown) * PANEL_DROP.toPx()
}

@Composable
internal fun IntroSkip() {
    if (!Intro.running) return
    val source = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxSize().clickable(interactionSource = source, indication = null) { Intro.finish() })
}
