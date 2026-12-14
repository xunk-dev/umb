package com.umbra.browser.web

import com.umbra.browser.designsystem.components.MicPlacement

internal data class QuickPick(val visible: List<String>, val rest: Int) {
    companion object {
        const val LIMIT = 5

        fun of(ids: List<String>, current: String, limit: Int = LIMIT): QuickPick {
            if (ids.size <= limit) return QuickPick(ids, 0)
            val head = ids.take(limit)
            val shown = if (current in head || current !in ids) head else head.dropLast(1) + current
            return QuickPick(shown, ids.size - limit)
        }
    }
}

internal object GhostSide {
    fun onLeft(micFraction: Float, rtl: Boolean): Boolean {
        val micAtLeft = MicPlacement.resolve(micFraction, if (rtl) 0f else 1f) < 0.5f
        return !micAtLeft
    }
}
