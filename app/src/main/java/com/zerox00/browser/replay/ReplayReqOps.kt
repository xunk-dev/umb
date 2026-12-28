package com.zerox00.browser.replay

import com.zerox00.browser.web.SiteFamily
import org.json.JSONArray
import org.json.JSONObject

internal object ReplayReqOps {
    private val CHANGING = setOf("POST", "PUT", "PATCH", "DELETE")
    private val SAFE = setOf("GET", "HEAD", "OPTIONS")

    fun changing(req: ReplayReq): Boolean = req.method in CHANGING || sends(req)

    fun sends(req: ReplayReq): Boolean = ReplayDyn.isFrame(req.data) && req.data.optString("dir") == "out"

    fun host(req: ReplayReq): String = ReplayReqJson.host(req.url)

    fun path(req: ReplayReq): String = ReplayReqJson.path(req.url)

    fun line(req: ReplayReq): String = req.method + " " + host(req) + path(req)

    fun assumeSent(req: ReplayReq?): Boolean = req != null && (sends(req) || (req.method !in SAFE && !ReplayDyn.isFrame(req.data)))

    fun hasData(macro: Macro): Boolean = canSwitch(macro, macro.kind)

    fun canSwitch(macro: Macro, kind: MacroKind): Boolean =
        if (kind == MacroKind.REQUESTS) macro.reqs.isNotEmpty() else macro.steps.isNotEmpty()

    fun switchTo(macro: Macro, kind: MacroKind): Macro =
        if (canSwitch(macro, kind) && kind != macro.kind) macro.copy(kind = kind, loop = null) else macro

    fun withReqs(macro: Macro, list: List<ReplayReq>): Macro = macro.copy(reqs = list, reqCount = list.size)

    fun status(req: ReplayReq, steps: Int): ReqStatus {
        val d = req.data
        val linked = d.optInt("c", -1) in 0 until steps
        val held = d.optString("nat").isNotEmpty() || d.optString("cant").isNotEmpty()
        val man = manualName(d)
        return when {
            !d.optBoolean("ok", true) -> ReqStatus(ReqState.CANT, d.optString("why").ifEmpty { "binary" })
            d.optBoolean("sens") -> ReqStatus(ReqState.CANT, "sens")
            held -> hold(d, linked)
            man != null -> ReqStatus(ReqState.MANUAL, man)
            (d.optJSONArray("b")?.length() ?: 0) > 0 || d.has("sig") -> ReqStatus(ReqState.LIVE)
            else -> ReqStatus(ReqState.READY)
        }
    }

    fun counts(reqs: List<ReplayReq>, steps: Int): Map<ReqState, Int> {
        val seen = reqs.filter { it.enabled }.map { status(it, steps).state }
        return ReqState.values().associateWith { state -> seen.count { it == state } }
    }

    fun bindingViews(req: ReplayReq): List<BindingView> {
        val out = mutableListOf<BindingView>()
        val list = req.data.optJSONArray("b")
        for (at in 0 until (list?.length() ?: 0)) {
            val item = list?.optJSONObject(at) ?: continue
            val src = item.optJSONObject("s") ?: continue
            out += BindingView(item.optString("w"), item.optString("n"), describe(src), stateOf(src))
        }
        req.data.optJSONObject("sig")?.let { sig ->
            out += BindingView(sig.optString("w"), sig.optString("n"), formula(sig.optJSONObject("f")), BindState.FORMULA)
        }
        return out
    }

    fun deps(req: ReplayReq): List<Int> {
        val list = req.data.optJSONArray("dep") ?: return emptyList()
        return (0 until list.length()).map { list.optInt(it, -1) }
    }

    fun requiredBy(reqs: List<ReplayReq>, id: Int): List<Int> = reqs.filter { it.enabled && id in deps(it) }.map { it.id }

    fun setEnabled(macro: Macro, id: Int, on: Boolean): Macro = edit(macro, id) { it.put("on", on) }

    fun setBody(macro: Macro, id: Int, body: String): Macro {
        val req = macro.reqs.firstOrNull { it.id == id } ?: return macro
        val kind = req.data.optString("bk")
        val open = req.data.optBoolean("ok", true) && kind != "none"
        if (!open || body.length > ReplayOps.MAX_BODY || !ReplayReqBody.valid(kind, body)) return macro
        return edit(macro, id) { data ->
            val binds = bindingList(data)
            data.put("bd", ReplayReqBody.clean(kind, body, binds))
            data.put("b", JSONArray(binds))
        }
    }

    fun delete(macro: Macro, id: Int): Macro {
        if (macro.reqs.none { it.id == id }) return macro
        val map = HashMap<Int, Int>()
        macro.reqs.filter { it.id != id }.forEachIndexed { at, req -> map[req.id] = at }
        val kept = macro.reqs.filter { it.id != id }.map { remap(it, map) }
        return withReqs(macro, kept)
    }

    fun guarded(req: ReplayReq, bases: Set<String>, socketsOk: Boolean = false): ReplayReq {
        val host = host(req)
        val bad = when {
            ReplayDyn.isFrame(req.data) && !socketsOk -> "ws"
            host.isEmpty() || !SiteFamily.allows(bases, host) -> "foreign"
            ReplayReqJson.pays(req) -> "payment"
            req.data.optBoolean("sens") -> "sens"
            else -> ""
        }
        if (bad.isEmpty()) return req
        val copy = JSONObject(req.data.toString())
        ReplayReqJson.block(copy, bad)
        return ReplayReq(copy)
    }

    fun fit(reqs: List<ReplayReq>): List<ReplayReq> {
        var total = reqs.sumOf { ReplayReqJson.size(it) }
        if (total <= ReplayOps.MAX_REQ_BYTES) return reqs
        val out = reqs.toMutableList()
        for (at in out.indices.sortedByDescending { ReplayReqJson.size(out[it]) }) {
            if (total <= ReplayOps.MAX_REQ_BYTES) break
            total -= ReplayReqJson.size(out[at])
            out[at] = ReplayReqJson.oversize(out[at])
        }
        return out
    }

    fun setGap(macro: Macro, ms: Int): Macro = macro.copy(minGap = ms.coerceIn(0, MAX_GAP))

    private const val MAX_GAP = 10_000

    private fun hold(d: JSONObject, linked: Boolean): ReqStatus {
        val why = d.optString("nat").ifEmpty { d.optString("cant") }
        return ReqStatus(if (linked) ReqState.NATIVE else ReqState.CANT, why)
    }

    private fun manualName(d: JSONObject): String? {
        val list = d.optJSONArray("b") ?: return null
        for (at in 0 until list.length()) {
            val item = list.optJSONObject(at) ?: continue
            if (item.optJSONObject("s")?.optInt("man") == 1) return item.optString("n")
        }
        return null
    }

    private fun describe(src: JSONObject): String = when (src.optString("k")) {
        "resp" -> "resp#" + (src.optInt("i") + 1) + ":" + src.optString("h").ifEmpty { src.optString("p") } + src.optString("pk").let { if (it.isEmpty()) "" else " ($it)" }
        "html" -> "html"
        "dom" -> "dom:" + src.optString("n") + "@" + src.optString("a")
        "gen" -> "gen:" + src.optString("f")
        "inc" -> "inc:+" + src.optInt("st")
        else -> src.optString("k") + ":" + src.optString("n") + src.optString("p").let { if (it.isEmpty()) "" else ".$it" }
    }

    private fun stateOf(src: JSONObject): BindState = when {
        src.optInt("man") == 1 -> BindState.MANUAL
        src.optString("k") == "gen" || src.optString("k") == "inc" -> BindState.GENERATED
        else -> BindState.BOUND
    }

    private fun formula(f: JSONObject?): String {
        val parts = f?.optJSONArray("p")
        val names = (0 until (parts?.length() ?: 0)).joinToString("+") { parts?.optString(it).orEmpty() }
        return f?.optString("a").orEmpty() + "(" + names + ")"
    }

    private fun bindingList(data: JSONObject): MutableList<JSONObject> {
        val list = data.optJSONArray("b")
        return (0 until (list?.length() ?: 0)).mapNotNull { list?.optJSONObject(it) }.toMutableList()
    }

    private fun edit(macro: Macro, id: Int, change: (JSONObject) -> Unit): Macro {
        if (macro.reqs.none { it.id == id }) return macro
        val list = macro.reqs.map { req ->
            if (req.id != id) req else ReplayReq(JSONObject(req.data.toString()).also(change))
        }
        return withReqs(macro, list)
    }

    private fun remap(req: ReplayReq, map: Map<Int, Int>): ReplayReq {
        val copy = JSONObject(req.data.toString())
        copy.put("id", map.getValue(req.id))
        val dep = deps(req).mapNotNull { map[it] }
        if (dep.isEmpty()) copy.remove("dep") else copy.put("dep", JSONArray(dep))
        val binds = bindingList(copy)
        binds.forEach { item -> remapSource(item, map) }
        copy.put("b", JSONArray(binds))
        remapSignature(copy, map)
        ReplayBranch.remap(copy, map)
        return ReplayReq(copy)
    }

    private fun remapSource(item: JSONObject, map: Map<Int, Int>) {
        val src = item.optJSONObject("s") ?: return
        if (src.optString("k") != "resp") return
        val next = map[src.optInt("i")]
        if (next == null) {
            item.put("s", ReplayReqClean.manual(item.optString("w"), item.optString("n")).getJSONObject("s"))
        } else {
            src.put("i", next)
        }
    }

    private fun remapSignature(copy: JSONObject, map: Map<Int, Int>) {
        val key = copy.optJSONObject("sig")?.optJSONObject("f")?.optJSONObject("k") ?: return
        if (key.optString("k") != "resp") return
        val next = map[key.optInt("i")]
        if (next == null) ReplayReqJson.block(copy, "dep") else key.put("i", next)
    }
}
