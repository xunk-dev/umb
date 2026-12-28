package com.zerox00.browser.web

import kotlin.math.abs

internal object PullMath {
    const val ARMED = 1f
    private const val LIMIT = 1.4f
    private const val DRAG = 0.5f
    private const val STEEP = 1.5f

    fun progress(dx: Float, dy: Float, threshold: Float): Float {
        if (threshold <= 0f || dy <= 0f || dy < abs(dx) * STEEP) return 0f
        return (dy * DRAG / threshold).coerceAtMost(LIMIT)
    }
}
