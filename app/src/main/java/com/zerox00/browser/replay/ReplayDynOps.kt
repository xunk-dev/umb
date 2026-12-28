package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONObject

internal object ReplayDynOps {
    fun size(macro: Macro): Int = if (macro.kind == MacroKind.REQUESTS) macro.reqs.size else macro.steps.size

    fun setLoop(macro: Macro, spec: JSONObject?): Macro = macro.copy(loop = ReplayDyn.loop(spec, size(macro)))

    fun newLoop(macro: Macro): JSONObject {
        val last = (size(macro) - 1).coerceAtLeast(0)
        return JSONObject().put("from", 0).put("to", last).put("max", ReplayDyn.DEFAULT_ITER).put("gap", ReplayDyn.DEFAULT_GAP).put("on", true)
    }

    fun setWs(macro: Macro, on: Boolean): Macro = macro.copy(ws = on && macro.reqs.any { ReplayDyn.isFrame(it.data) })

    fun setStepWait(macro: Macro, index: Int, spec: JSONObject?): Macro {
        val old = macro.steps.getOrNull(index) ?: return macro
        val data = JSONObject(old.data.toString())
        val clean = ReplayDyn.wait(spec)
        if (clean == null) data.remove("wu") else data.put("wu", clean)
        return macro.copy(steps = macro.steps.mapIndexed { at, step -> if (at == index) ReplayStep(data) else step })
    }

    fun setStepCond(macro: Macro, index: Int, spec: JSONObject?): Macro {
        val old = macro.steps.getOrNull(index) ?: return macro
        val data = JSONObject(old.data.toString())
        val clean = ReplayDyn.cond(spec)
        if (clean == null) data.remove("cd") else data.put("cd", clean)
        return macro.copy(steps = macro.steps.mapIndexed { at, step -> if (at == index) ReplayStep(data) else step })
    }

    fun setReqCond(macro: Macro, id: Int, spec: JSONObject?): Macro = editReq(macro, id) { data ->
        val clean = ReplayDyn.cond(spec)
        if (clean == null) data.remove("cd") else data.put("cd", clean)
    }

    fun setReqWait(macro: Macro, id: Int, spec: JSONObject?): Macro = editReq(macro, id) { data ->
        val clean = ReplayDyn.wait(spec)
        if (clean == null) data.remove("wu") else data.put("wu", clean)
    }

    fun setReqRule(macro: Macro, id: Int, spec: JSONObject?): Macro = editReq(macro, id) { data ->
        val clean = ReplayRule.clean(spec)
        if (clean == null) data.remove("ex") else data.put("ex", clean)
    }

    fun setReqBranch(macro: Macro, id: Int, spec: JSONObject?): Macro = editReq(macro, id) { data ->
        val clean = ReplayBranch.clean(spec, id)
        if (clean == null) data.remove("br") else data.put("br", clean)
    }

    fun addVary(macro: Macro, id: Int, item: JSONObject): Macro = editReq(macro, id) { data ->
        val list = JSONArray()
        val old = data.optJSONArray("vy")
        for (at in 0 until (old?.length() ?: 0)) list.put(old?.get(at))
        list.put(item)
        put(data, ReplayDyn.vary(list))
    }

    fun removeVary(macro: Macro, id: Int, at: Int): Macro = editReq(macro, id) { data ->
        val old = data.optJSONArray("vy")
        val list = JSONArray()
        for (n in 0 until (old?.length() ?: 0)) if (n != at) list.put(old?.get(n))
        put(data, list)
    }

    fun varyList(req: ReplayReq): List<JSONObject> {
        val list = req.data.optJSONArray("vy")
        return (0 until (list?.length() ?: 0)).mapNotNull { list?.optJSONObject(it) }
    }

    fun varyLine(item: JSONObject): String {
        val tail = when (item.optString("m")) {
            "list" -> item.optJSONArray("vals")?.let { v -> (0 until v.length()).joinToString(",") { v.optString(it) } }.orEmpty()
            "range" -> item.optLong("lo").toString() + ".." + item.optLong("hi")
            else -> item.optString("sel") + " ~ " + item.optString("has")
        }
        return item.optString("n") + " = " + tail.take(60)
    }

    fun varyItem(where: String, name: String, mode: String, a: String, b: String, c: String, d: String): JSONObject {
        val out = JSONObject().put("w", where).put("n", name.trim()).put("m", mode)
        when (mode) {
            "list" -> out.put("vals", JSONArray(a.split(",").map { it.trim() }.filter { it.isNotEmpty() }))
            "range" -> out.put("lo", a.trim().toLongOrNull() ?: Long.MIN_VALUE).put("hi", b.trim().toLongOrNull() ?: Long.MIN_VALUE).put("num", true)
            else -> out.put("sel", a.trim()).put("has", b.trim()).put("yes", c.trim()).put("no", d.trim())
        }
        return out
    }

    private fun put(data: JSONObject, list: JSONArray) {
        if (list.length() == 0) data.remove("vy") else data.put("vy", list)
    }

    private fun editReq(macro: Macro, id: Int, change: (JSONObject) -> Unit): Macro {
        if (macro.reqs.none { it.id == id }) return macro
        val list = macro.reqs.map { req -> if (req.id != id) req else ReplayReq(JSONObject(req.data.toString()).also(change)) }
        return ReplayReqOps.withReqs(macro, list)
    }
}
