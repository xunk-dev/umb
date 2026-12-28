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
import kotlin.math.pow
import kotlin.math.sin

private const val MAX_STEP = 0.05f
private const val NANOS = 1_000_000_000f
private const val OVERSHOOT = 1.6f

internal object Intro {
    const val END = 4.75f
    const val LANDED = 1.6f
    var time by mutableFloatStateOf(0f)
    val running by derivedStateOf { time < END }

    fun finish() {
        time = END
    }

    fun seg(from: Float, to: Float): Float = ((time - from) / (to - from)).coerceIn(0f, 1f)

    fun ease(from: Float, to: Float): Float = 1f - (1f - seg(from, to)).pow(3)

    fun smooth(from: Float, to: Float): Float = seg(from, to).let { it * it * (3f - 2f * it) }

    fun pulse(from: Float, to: Float): Float = sin(PI.toFloat() * seg(from, to)).coerceAtLeast(0f)

    fun back(from: Float, to: Float): Float {
        val x = seg(from, to) - 1f
        return 1f + (OVERSHOOT + 1f) * x * x * x + OVERSHOOT * x * x
    }

    fun trace(): Float = smooth(1.55f, 2.4f)

    fun fill(): Float = smooth(2.15f, 2.95f)

    fun unfurl(): Float = 0.72f + 0.28f * back(2.15f, 2.95f)

    fun ghostLight(): Float = ease(2.25f, 3f)

    fun alive(): Float = smooth(2.8f, 3.6f)

    fun nameAlpha(): Float = ease(2.8f, 3.3f)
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
