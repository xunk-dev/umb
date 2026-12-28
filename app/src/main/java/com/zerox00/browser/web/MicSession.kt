package com.zerox00.browser.web

enum class MicState { IDLE, OPEN, PLAYING, ENDED, FAILED }

enum class MicLevel {
    AUTO,
    SEMI,
    MANUAL;

    fun lower(): MicLevel = when (this) {
        AUTO -> SEMI
        SEMI -> MANUAL
        MANUAL -> MANUAL
    }
}

data class MicLimits(
    val playStartMs: Long = 5000,
    val leadMs: Long = 300,
    val tailMs: Long = 250,
    val endMarginMs: Long = 4000,
    val autoStartMs: Long = 16000,
    val sendMs: Long = 10000,
    val armMs: Long = 15000,
)

class MicSession(
    private val clock: () -> Long,
    private val limits: MicLimits = MicLimits(),
) {
    var state: MicState = MicState.IDLE
        private set
    var level: MicLevel = MicLevel.AUTO
        private set
    private var auto = false
    private var deadline = NO_DEADLINE

    val busy: Boolean get() = auto || state == MicState.PLAYING

    fun expectCall() {
        reset()
        expectPlayStart()
    }

    fun expectPlayStart(waitMs: Long = limits.playStartMs) {
        clearFinished()
        deadline = clock() + waitMs
    }

    fun beginAuto() {
        clearFinished()
        auto = true
        deadline = clock() + limits.autoStartMs
    }

    fun demote() {
        settle(MicState.IDLE)
        level = level.lower()
    }

    fun onSignal(signal: MicSignal) {
        when (signal.event) {
            MicEvent.OPEN -> if (state != MicState.PLAYING) state = MicState.OPEN
            MicEvent.CLOSE -> closeMic()
            MicEvent.PLAY -> startPlaying(signal.detail)
            MicEvent.END -> if (auto) awaitSend() else settle(MicState.ENDED)
            MicEvent.SENT -> settle(MicState.ENDED)
            MicEvent.UNSURE -> settle(MicState.IDLE)
            MicEvent.ERROR, MicEvent.MISS -> fail()
            MicEvent.CAM_OPEN, MicEvent.CAM_CLOSE -> Unit
        }
    }

    fun check(): Boolean {
        if (deadline == NO_DEADLINE || clock() < deadline) return false
        fail()
        return true
    }

    fun msUntilDeadline(): Long? =
        if (deadline == NO_DEADLINE) null else maxOf(0L, deadline - clock())

    fun reset() {
        settle(MicState.IDLE)
    }

    fun retryAuto() {
        level = MicLevel.AUTO
    }

    private fun clearFinished() {
        if (state == MicState.FAILED || state == MicState.ENDED) state = MicState.IDLE
    }

    private fun closeMic() {
        settle(if (state == MicState.PLAYING) MicState.ENDED else MicState.IDLE)
    }

    private fun startPlaying(detail: String) {
        val seconds = detail.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        state = MicState.PLAYING
        deadline = clock() + limits.leadMs + (seconds * 1000).toLong() + limits.tailMs + limits.endMarginMs
    }

    private fun awaitSend() {
        state = MicState.PLAYING
        deadline = clock() + limits.sendMs
    }

    private fun settle(next: MicState) {
        deadline = NO_DEADLINE
        auto = false
        state = next
    }

    private fun fail() {
        settle(MicState.FAILED)
        level = level.lower()
    }

    private companion object {
        const val NO_DEADLINE = -1L
    }
}
