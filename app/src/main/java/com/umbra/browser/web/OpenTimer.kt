package com.umbra.browser.web

internal class OpenTimer(private val clock: () -> Long) {
    private var started = -1L

    fun start() {
        started = clock()
    }

    fun finish(): Long? {
        if (started < 0) return null
        val elapsed = clock() - started
        started = -1L
        return elapsed
    }
}
