package com.zerox00.browser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import com.zerox00.browser.designsystem.components.MASCOT_ART
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import kotlin.math.sin

private const val FRAME_NANOS = 32_000_000L
private const val SECOND = 1_000_000_000f
private const val MAX_STEP = 0.1f
private const val FOLLOW = 0.22f
private const val BLINK_EVERY = 3.4f
private const val BLINK_AT = 1.6f
private const val BLINK_LENGTH = 0.22f
private const val ART_PER_UNIT = 1.36f

internal object Life {
    var time by mutableFloatStateOf(0f)
    var look by mutableStateOf(Offset.Zero)
    var target = Offset.Zero

    fun tick(step: Float) {
        time += step
        look += (target - look) * FOLLOW
    }

    fun breath(): Float = sin(time * 1.7f) * Intro.alive()

    fun blink(): Float {
        if (Intro.running) return 1f
        val at = (time % BLINK_EVERY - BLINK_AT) / BLINK_LENGTH
        if (at <= 0f || at >= 1f) return 1f
        return 1f - sin(at * Math.PI.toFloat()) * 0.95f
    }

    fun warp(x: Float, y: Float): Offset {
        val amount = Intro.alive()
        val k = (213f + y * 0.734f - 190f) / 530f
        val sway = sin(time * 0.9f + k * 3.1f) * 3.2f * (1f - 0.6f * k)
        val flutter = sin(time * 2.3f + k * 11f) * 2.2f * soft(k, 0.55f, 1f)
        val rise = sin(time * 1.7f) * 4f * (1f - soft(k, 0.65f, 1f))
        val swell = sin(time * 1.7f - k * 2.2f) * 0.011f * soft(k, 0.15f, 0.8f)
        val dx = (x - MASCOT_ART / 2f) * swell + (sway + flutter) * ART_PER_UNIT
        return Offset(x + dx * amount, y + rise * ART_PER_UNIT * amount)
    }

    private fun soft(value: Float, from: Float, to: Float): Float {
        val x = ((value - from) / (to - from)).coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }
}

@Composable
internal fun LifeDriver() {
    val motion = rememberMotionAllowed()
    LaunchedEffect(motion) {
        if (!motion) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            if (now - last < FRAME_NANOS) continue
            Life.tick(((now - last) / SECOND).coerceAtMost(MAX_STEP))
            last = now
        }
    }
}
