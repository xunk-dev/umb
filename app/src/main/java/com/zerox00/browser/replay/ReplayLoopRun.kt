package com.zerox00.browser.replay

import org.json.JSONObject

internal class ReplayLoopRun {
    var iter = 0
        private set
    var max = 0
        private set
    var sent = 0
        private set
    private var spec: JSONObject? = null
    private var startedAt = 0L

    val active: Boolean get() = spec != null

    fun begin(macro: Macro, now: Long) {
        reset()
        spec = macro.loop?.takeIf { it.optBoolean("on", true) }
        max = spec?.optInt("max") ?: 0
        startedAt = now
    }

    fun reset() {
        spec = null
        iter = 0
        max = 0
        sent = 0
    }

    fun onMessage(msg: JSONObject) {
        iter = msg.optInt("k").coerceIn(0, ReplayDyn.MAX_ITER)
        max = msg.optInt("n", max).coerceIn(0, ReplayDyn.MAX_ITER)
    }

    fun counted() {
        sent = (sent + 1).coerceAtMost(ReplayDyn.MAX_SENT)
    }

    fun advance(index: Int): Int {
        val loop = spec ?: return index
        if (index != loop.optInt("to") + 1 || iter + 1 >= loop.optInt("max")) return index
        iter++
        return loop.optInt("from")
    }

    fun expired(now: Long): Boolean {
        val loop = spec ?: return false
        return now - startedAt > loop.optInt("left")
    }

    fun apply(cmd: JSONObject, now: Long): JSONObject {
        val loop = spec ?: return cmd
        val left = (loop.optInt("left") - (now - startedAt)).coerceIn(1_000L, ReplayDyn.MAX_LEFT.toLong()).toInt()
        val copy = JSONObject(loop.toString()).put("left", left)
        return cmd.put("loops", copy).put("iter", iter).put("sent", sent)
    }
}
