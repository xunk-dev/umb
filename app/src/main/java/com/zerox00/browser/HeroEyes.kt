package com.zerox00.browser

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.zerox00.browser.designsystem.components.MascotEyes
import kotlin.math.PI
import kotlin.math.sin

private const val EYES_X = 386f / 640f
private const val EYES_Y = 274.5f / 640f
private const val START_SCALE = 1.6f
private const val GLANCE = 0.035f
private const val ARC = 0.08f

private fun lidOpening(): Float {
    val opened = Intro.ease(0.1f, 0.35f).coerceAtLeast(0.04f)
    return opened * (1f - Intro.pulse(0.48f, 0.68f) * 0.96f)
}

@Composable
fun HeroEyes(unit: Dp, height: Dp, modifier: Modifier = Modifier) {
    if (!Intro.running) return
    val mascot = unit * HeroGeometry.MASCOT_SIZE
    val top = unit * HeroGeometry.MASCOT_TOP
    Box(modifier.offset(y = top)) {
        MascotEyes(
            Modifier.requiredSize(mascot).graphicsLayer {
                val flight = Intro.smooth(1.02f, 1.6f)
                val away = 1f - flight
                val scale = 1f + (START_SCALE - 1f) * away
                val startX = -(EYES_X - 0.5f) * mascot.toPx()
                val startY = (height / 2 - top - mascot * EYES_Y).toPx()
                val glance = sin(2f * PI.toFloat() * Intro.seg(0.72f, 1.02f)) * GLANCE * unit.toPx()
                val arc = Intro.pulse(1.02f, 1.6f) * ARC * unit.toPx()
                transformOrigin = TransformOrigin(EYES_X, EYES_Y)
                scaleX = scale
                scaleY = scale * lidOpening()
                translationX = startX * (1f - Intro.ease(1.02f, 1.6f)) + glance - arc
                translationY = startY * away - arc
            },
        )
    }
}
