package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONObject

internal object ReplayDyn {
    const val DEFAULT_ITER = 20
    const val MAX_ITER = 200
    const val DEFAULT_GAP = 800
    const val MIN_GAP = 300
    const val MAX_GAP = 60_000
    const val DEFAULT_LEFT = 600_000
    const val MAX_LEFT = 3_600_000
    const val MAX_SENT = 1000
    const val MAX_FRAMES = 300
    const val MAX_VARY = 20
    const val MAX_LIST = 50
    const val CELLS = 64
    private const val MAX_RANGE = 1_000_000_000L
    private val WAITS = setOf("visible", "text", "req", "resp", "region")
    private val STOPS = setOf("miss", "text", "resp")
    private val CONDS = setOf("visible", "gone", "text", "notext")
    private val MODES = setOf("list", "range", "rule")
    private val WHERES = setOf("q", "h", "j", "f", "m")

    fun isSocket(url: String): Boolean = url.startsWith("wss://") || url.startsWith("ws://")

    fun isFrame(data: JSONObject): Boolean = data.optInt("ws") == 1

    fun text(raw: JSONObject, key: String, max: Int): String = raw.optString(key).take(max)

    fun loop(raw: JSONObject?, size: Int, imported: Boolean = false): JSONObject? {
        if (raw == null || size <= 0) return null
        val from = raw.optInt("from", 0).coerceIn(0, size - 1)
        val to = raw.optInt("to", from).coerceIn(0, size - 1)
        if (to < from) return null
        val out = JSONObject()
            .put("from", from)
            .put("to", to)
            .put("max", raw.optInt("max", DEFAULT_ITER).coerceIn(1, MAX_ITER))
            .put("gap", raw.optInt("gap", DEFAULT_GAP).coerceIn(MIN_GAP, MAX_GAP))
            .put("left", raw.optInt("left", DEFAULT_LEFT).coerceIn(10_000, MAX_LEFT))
            .put("on", raw.optBoolean("on", true) && !imported)
        stop(raw.optJSONObject("stop"))?.let { out.put("stop", it) }
        return out
    }

    fun stop(raw: JSONObject?): JSONObject? {
        val kind = raw?.optString("k").orEmpty()
        if (raw == null || kind !in STOPS) return null
        val out = JSONObject().put("k", kind)
        if (kind != "resp") out.put("sel", text(raw, "sel", 200))
        if (kind == "text") out.put("text", text(raw, "text", 120))
        if (kind == "resp") {
            out.put("i", raw.optInt("i", -1).coerceIn(-1, ReplayOps.MAX_REQ))
            out.put("p", text(raw, "p", 200)).put("v", text(raw, "v", 120))
        }
        val needed = if (kind == "resp") out.optString("p") else out.optString("sel")
        return if (needed.isEmpty()) null else out
    }

    fun cond(raw: JSONObject?): JSONObject? {
        val kind = raw?.optString("k").orEmpty()
        if (raw == null || kind !in CONDS) return null
        val out = JSONObject().put("k", kind).put("sel", text(raw, "sel", 200))
        val needsText = kind == "text" || kind == "notext"
        if (needsText) out.put("text", text(raw, "text", 120))
        val ok = out.optString("sel").isNotEmpty() && (!needsText || out.optString("text").isNotEmpty())
        return if (ok) out else null
    }

    fun wait(raw: JSONObject?): JSONObject? {
        val kind = raw?.optString("k").orEmpty()
        if (raw == null || kind !in WAITS) return null
        val out = JSONObject().put("k", kind).put("to", raw.optInt("to", 10_000).coerceIn(200, 60_000))
        when (kind) {
            "visible" -> out.put("sel", text(raw, "sel", 200))
            "text" -> out.put("sel", text(raw, "sel", 200)).put("text", text(raw, "text", 120))
            "req" -> out.put("pt", text(raw, "pt", 200))
            "resp" -> out.put("i", raw.optInt("i", -1).coerceIn(-1, ReplayOps.MAX_REQ)).put("p", text(raw, "p", 200))
            else -> if (!region(raw, out)) return null
        }
        return if (complete(out)) out else null
    }

    private fun complete(out: JSONObject): Boolean = when (out.optString("k")) {
        "visible" -> out.optString("sel").isNotEmpty()
        "text" -> out.optString("sel").isNotEmpty() && out.optString("text").isNotEmpty()
        "req" -> out.optString("pt").isNotEmpty()
        "resp" -> out.optString("p").isNotEmpty()
        else -> true
    }

    private fun region(raw: JSONObject, out: JSONObject): Boolean {
        val sig = raw.optJSONArray("sig")
        if (sig == null || sig.length() != CELLS) return false
        val cells = JSONArray()
        for (at in 0 until CELLS) cells.put(sig.optInt(at).coerceIn(0, 255))
        listOf("x", "y", "w", "h").forEach { out.put(it, raw.optInt(it).coerceIn(0, 1000)) }
        out.put("tol", raw.optInt("tol", 12).coerceIn(0, 100)).put("sig", cells)
        text(raw, "sel", 200).takeIf { it.isNotEmpty() }?.let { out.put("sel", it) }
        return true
    }

    fun vary(raw: JSONArray?): JSONArray {
        val out = JSONArray()
        for (at in 0 until minOf(raw?.length() ?: 0, MAX_VARY)) {
            one(raw?.optJSONObject(at))?.let { out.put(it) }
        }
        return out
    }

    private fun one(raw: JSONObject?): JSONObject? {
        val where = raw?.optString("w").orEmpty()
        val name = raw?.optString("n").orEmpty()
        val mode = raw?.optString("m").orEmpty()
        if (raw == null || where !in WHERES || name.length !in 1..200 || mode !in MODES) return null
        if (ReplayReqClean.secretName(name)) return null
        val out = JSONObject().put("w", where).put("n", name).put("m", mode)
        if (raw.optBoolean("num")) out.put("num", true)
        val ok = when (mode) {
            "list" -> list(raw, out)
            "range" -> range(raw, out)
            else -> rule(raw, out)
        }
        return if (ok) out else null
    }

    private fun list(raw: JSONObject, out: JSONObject): Boolean {
        val vals = raw.optJSONArray("vals") ?: return false
        val kept = JSONArray()
        for (at in 0 until minOf(vals.length(), MAX_LIST)) {
            vals.optString(at).take(80).takeIf { it.isNotEmpty() }?.let { kept.put(it) }
        }
        out.put("vals", kept)
        return kept.length() > 0
    }

    private fun range(raw: JSONObject, out: JSONObject): Boolean {
        val lo = raw.optLong("lo", Long.MIN_VALUE)
        val hi = raw.optLong("hi", Long.MIN_VALUE)
        val bad = lo == Long.MIN_VALUE || hi == Long.MIN_VALUE || hi < lo || lo < -MAX_RANGE || hi > MAX_RANGE
        if (!bad) out.put("lo", lo).put("hi", hi)
        return !bad
    }

    private fun rule(raw: JSONObject, out: JSONObject): Boolean {
        out.put("sel", text(raw, "sel", 200)).put("a", text(raw, "a", 40).ifEmpty { "text" })
        out.put("has", text(raw, "has", 80)).put("yes", text(raw, "yes", 80)).put("no", text(raw, "no", 80))
        return out.optString("sel").isNotEmpty() && out.optString("has").isNotEmpty() && out.optString("yes").isNotEmpty()
    }

    fun keep(out: JSONObject, raw: JSONObject) {
        if (raw.optInt("ws") == 1) {
            out.put("ws", 1).put("dir", if (raw.optString("dir") == "in") "in" else "out")
        }
        wait(raw.optJSONObject("wu"))?.let { out.put("wu", it) }
        cond(raw.optJSONObject("cd"))?.let { out.put("cd", it) }
        val vary = vary(raw.optJSONArray("vy"))
        if (vary.length() > 0) out.put("vy", vary)
    }

    fun estimate(macro: Macro): Int {
        val size = if (macro.kind == MacroKind.REQUESTS) macro.reqs.count { it.enabled } else macro.steps.size
        val spec = macro.loop?.takeIf { it.optBoolean("on", true) } ?: return size
        val body = spec.optInt("to") - spec.optInt("from") + 1
        return (size - body + body * spec.optInt("max")).coerceAtMost(MAX_SENT)
    }
}
