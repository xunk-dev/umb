package com.umbra.browser.designsystem.components

enum class MicVisual { READY, RECORDING, SENT, FAILED }

object MicPlacement {
    const val UNSET = -1f

    fun range(containerPx: Float, sizePx: Float, marginPx: Float): Float =
        maxOf(0f, containerPx - sizePx - 2f * marginPx)

    fun toPx(fraction: Float, containerPx: Float, sizePx: Float, marginPx: Float): Float =
        marginPx + fraction.coerceIn(0f, 1f) * range(containerPx, sizePx, marginPx)

    fun toFraction(px: Float, containerPx: Float, sizePx: Float, marginPx: Float): Float {
        val span = range(containerPx, sizePx, marginPx)
        return if (span <= 0f) 1f else ((px - marginPx) / span).coerceIn(0f, 1f)
    }

    fun resolve(fraction: Float, atEnd: Float): Float =
        if (fraction < 0f) atEnd else fraction.coerceIn(0f, 1f)
}
