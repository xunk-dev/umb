package com.zerox00.browser.replay

import org.json.JSONObject

internal object ReplayBranch {
    val ACTIONS = listOf("run", "skip", "stop")

    fun clean(raw: JSONObject?, index: Int): JSONObject? {
        val out = ReplayRule.clean(raw) ?: return null
        val action = raw?.optString("do").orEmpty()
        val to = raw?.optInt("to", -1) ?: -1
        val fits = when (action) {
            "run" -> to >= 0 && to != index && to < ReplayOps.MAX_REQ
            "skip" -> to > index && to <= ReplayOps.MAX_REQ
            "stop" -> true
            else -> false
        }
        if (!fits) return null
        out.put("do", action)
        return if (action == "stop") out else out.put("to", to)
    }

    fun remap(data: JSONObject, map: Map<Int, Int>) {
        val branch = data.optJSONObject("br") ?: return
        if (!branch.has("to")) return
        val old = branch.optInt("to")
        val next = map[old] ?: if (branch.optString("do") == "skip" && old >= map.size + 1) map.size else null
        if (next == null) data.remove("br") else branch.put("to", next)
    }
}
