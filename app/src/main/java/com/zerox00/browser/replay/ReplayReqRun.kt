package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONObject

internal class ReplayReqRun {
    var status = 0
        private set
    var failStatus = 0
        private set
    var field = ""
        private set
    var report = ""
        private set

    fun reset() {
        report = ""
        status = 0
        failStatus = 0
        field = ""
    }

    fun sent(msg: JSONObject) {
        status = msg.optInt("s")
        field = ""
    }

    fun asked(msg: JSONObject) {
        field = msg.optString("field").take(MAX_FIELD)
    }

    fun failed(msg: JSONObject) {
        failStatus = msg.optInt("s")
        report = msg.optString("d").take(MAX_REPORT)
        field = ""
    }

    fun command(macro: Macro, from: Int, bases: Set<String>, keep: Boolean): JSONObject {
        report = ""
        val reqs = JSONArray()
        macro.reqs.forEach { reqs.put(ReplayReqOps.guarded(it, bases, macro.ws).data) }
        val steps = JSONArray()
        macro.steps.forEach { steps.put(it.data) }
        val opts = JSONObject()
            .put("timeout", TIMEOUT_MS)
            .put("minGap", macro.minGap)
            .put("speed", 1)
            .put("jitter", JITTER)
            .put("mode", "auto")
            .put("stopOnError", true)
        val cmd = JSONObject().put("cmd", "playReq").put("reqs", reqs).put("steps", steps).put("from", from).put("keep", keep).put("opts", opts)
        return cmd.put("vary", varyOf(macro))
    }

    private fun varyOf(macro: Macro): JSONObject {
        val out = JSONObject()
        macro.reqs.forEach { req -> req.data.optJSONArray("vy")?.takeIf { it.length() > 0 }?.let { out.put(req.id.toString(), it) } }
        return out
    }

    fun size(macro: Macro): Int = ReplayDynOps.size(macro)

    fun ran(macro: Macro, index: Int): Boolean =
        if (macro.kind == MacroKind.REQUESTS) ReplayReqOps.assumeSent(macro.reqs.getOrNull(index)) else macro.steps.getOrNull(index)?.type in RAN

    fun at(macro: Macro?, index: Int): Int =
        if (macro != null && macro.kind == MacroKind.REQUESTS) macro.reqs.count { it.enabled && it.id < index } else index

    fun shown(macro: Macro?): Int = when {
        macro == null -> 0
        macro.kind == MacroKind.REQUESTS -> macro.reqs.count { it.enabled }
        else -> macro.steps.size
    }

    fun uiCommand(macro: Macro, from: Int): JSONObject {
        val steps = JSONArray()
        macro.steps.forEach { steps.put(it.data) }
        val opts = JSONObject().put("timeout", 8000).put("retries", 1).put("jitter", 0.15).put("speed", 1).put("trusted", macro.trusted)
        return JSONObject().put("cmd", "play").put("steps", steps).put("from", from).put("opts", opts)
    }

    private companion object {
        const val MAX_FIELD = 60
        const val MAX_REPORT = 1200
        const val TIMEOUT_MS = 15_000
        const val JITTER = 0.1
        val RAN = setOf("click", "tap", "key")
    }
}
