package com.zerox00.browser.web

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
