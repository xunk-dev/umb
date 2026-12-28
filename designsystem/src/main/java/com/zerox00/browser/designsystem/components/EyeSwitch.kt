package com.zerox00.browser.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.theme.Palette
import com.zerox00.browser.designsystem.theme.Theme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

val EyeWidth: Dp = 72.dp
val EyeHeight: Dp = 39.dp

@Stable
internal class EyeGaze {
    val x = Animatable(0f)
    val y = Animatable(0f)
    val blink = Animatable(0f)

    suspend fun reset() {
        x.snapTo(0f)
        y.snapTo(0f)
        blink.snapTo(0f)
    }

    suspend fun glance() = coroutineScope {
        launch { x.animateTo(Random.nextFloat() * 2f - 1f, tween(260)) }
        launch { y.animateTo((Random.nextFloat() * 2f - 1f) * 0.6f, tween(260)) }
    }

    suspend fun blinkOnce() {
        blink.animateTo(1f, tween(70))
        blink.animateTo(0f, tween(110))
    }
}

@Composable
private fun rememberGaze(checked: Boolean): EyeGaze {
    val gaze = remember { EyeGaze() }
    LaunchedEffect(checked) {
        if (!checked) {
            gaze.reset()
            return@LaunchedEffect
        }
        var turns = 0
        while (true) {
            delay(Random.nextLong(1400L, 3200L))
            turns++
            gaze.glance()
            if (turns % 3 == 0) gaze.blinkOnce()
        }
    }
    return gaze
}

@Composable
private fun rememberPupil(checked: Boolean, pressed: Boolean): State<Float> {
    val flare = remember { Animatable(1f) }
    var previous by remember { mutableStateOf(checked) }
    LaunchedEffect(checked) {
        if (checked && !previous) {
            flare.snapTo(1.8f)
            flare.animateTo(1f, tween(900))
        }
        previous = checked
    }
    val squeeze = animateFloatAsState(if (pressed && checked) 0.7f else 1f, label = "pupilSqueeze")
    return remember { derivedStateOf { flare.value * squeeze.value } }
}

private fun eyeTarget(checked: Boolean, pressed: Boolean): Float = when {
    pressed && checked -> 0.72f
    pressed -> 0.22f
    checked -> 1f
    else -> 0f
}

@Composable
fun EyeSwitch(checked: Boolean, pressed: Boolean, modifier: Modifier = Modifier) {
    val colors = Theme.colors
    val paint = remember(colors) { EyePaint(colors.accent, colors.accentBright, colors.outline, Palette.DockRim) }
    val open = animateFloatAsState(
        targetValue = eyeTarget(checked, pressed),
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 180f),
        label = "eyeOpen",
    )
    val gaze = rememberGaze(checked)
    val pupil = rememberPupil(checked, pressed)
    Canvas(modifier.size(EyeWidth, EyeHeight)) {
        drawEye(EyeFrame(open.value, gaze.x.value, gaze.y.value, gaze.blink.value, pupil.value), paint)
    }
}
