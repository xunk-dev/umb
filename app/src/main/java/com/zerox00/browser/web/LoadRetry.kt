package com.zerox00.browser.web

internal class LoadRetry(private val delaysMs: List<Long> = listOf(1500L, 4000L, 9000L)) {
    private var used = 0

    fun next(): Long? = delaysMs.getOrNull(used)?.also { used++ }

    fun reset() {
        used = 0
    }
}
