package com.zerox00.browser

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import com.zerox00.browser.lock.LockGate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

private const val MAX_STEP = 0.05f
private const val NANOS = 1_000_000_000f

internal object Intro {
    const val END = 2.7f
    var time by mutableFloatStateOf(0f)
    val running by derivedStateOf { time < END }

    fun finish() {
        time = END
    }

    fun seg(from: Float, to: Float): Float = ((time - from) / (to - from)).coerceIn(0f, 1f)

    fun ease(from: Float, to: Float): Float = 1f - (1f - seg(from, to)).pow(3)

    fun smooth(from: Float, to: Float): Float = seg(from, to).let { it * it * (3f - 2f * it) }

    fun pulse(from: Float, to: Float): Float = sin(PI.toFloat() * seg(from, to)).coerceAtLeast(0f)

    fun noise(seed: Int): Float = abs(sin(seed * 91.7f) * 43758.5f) % 1f

    fun frame(): Int = (time * 22f).toInt()

    fun burst(): Float = pulse(2.25f, 2.45f) * 0.35f

    fun nameGlitch(): Float = if (time < 2.25f) (1f - seg(1.55f, 2.25f)).pow(1.5f) else burst()

    fun nameAlpha(): Float {
        val flicker = time < 1.95f && noise(frame()) < 0.25f
        return seg(1.55f, 1.75f) * if (flicker) 0.2f else 1f
    }
}

@Composable
internal fun IntroDriver(skip: Boolean) {
    val context = LocalContext.current
    val locked = LockGate.locked
    LaunchedEffect(skip, locked) {
        val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        if (skip || scale == 0f) Intro.finish()
        if (locked || !Intro.running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (Intro.running) {
            val now = withFrameNanos { it }
            Intro.time = (Intro.time + ((now - last) / NANOS).coerceAtMost(MAX_STEP)).coerceAtMost(Intro.END)
            last = now
        }
    }
}
