package com.zerox00.browser

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.zerox00.browser.designsystem.components.EYES_CENTER_X
import com.zerox00.browser.designsystem.components.EYES_CENTER_Y
import com.zerox00.browser.designsystem.components.EyePose
import com.zerox00.browser.designsystem.components.MASCOT_ART
import com.zerox00.browser.designsystem.components.MascotEyes
import kotlin.math.PI
import kotlin.math.sin

private const val EYES_X = EYES_CENTER_X / MASCOT_ART
private const val EYES_Y = EYES_CENTER_Y / MASCOT_ART
private const val START_SCALE = 1.6f
private const val GLANCE = 0.035f
private const val ARC = 0.08f

private fun lidOpening(): Float {
    val opened = Intro.ease(0.1f, 0.35f).coerceAtLeast(0.04f)
    return opened * (1f - Intro.pulse(0.48f, 0.68f) * 0.96f)
}

private fun introPose(): EyePose = EyePose(
    lid = lidOpening() * Life.blink(),
    alert = Intro.smooth(0.55f, 0.72f) * (1f - Intro.smooth(1.95f, 2.3f)),
    look = Life.look,
    ambient = Intro.fill(),
)

@Composable
fun HeroEyes(unit: Dp, height: Dp, modifier: Modifier = Modifier) {
    val mascot = unit * HeroGeometry.MASCOT_SIZE
    val top = unit * HeroGeometry.MASCOT_TOP
    Box(modifier.offset(y = top)) {
        MascotEyes(
            Modifier.requiredSize(mascot).graphicsLayer {
                val flight = Intro.smooth(1.02f, Intro.LANDED)
                val away = 1f - flight
                val scale = 1f + (START_SCALE - 1f) * away
                val startX = -(EYES_X - 0.5f) * mascot.toPx()
                val startY = (height / 2 - top - mascot * EYES_Y).toPx()
                val glance = sin(2f * PI.toFloat() * Intro.seg(0.72f, 1.02f)) * GLANCE * unit.toPx()
                val arc = Intro.pulse(1.02f, Intro.LANDED) * ARC * unit.toPx()
                transformOrigin = TransformOrigin(EYES_X, EYES_Y)
                scaleX = scale
                scaleY = scale
                val eyes = Offset(EYES_CENTER_X, EYES_CENTER_Y)
                val drift = (Life.warp(eyes.x, eyes.y) - eyes) * (mascot.toPx() / MASCOT_ART)
                translationX = startX * (1f - Intro.ease(1.02f, Intro.LANDED)) + glance - arc + drift.x
                translationY = startY * away - arc + drift.y
            },
            ::introPose,
        )
    }
}
