package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONObject

enum class FindKind { LINK, ADOPT, GENERATE, RULE, SKIP, TYPED, UNKNOWN }

data class Finding(
    val kind: FindKind,
    val id: Int,
    val where: String = "",
    val name: String = "",
    val first: String = "",
    val second: String = "",
    val source: JSONObject? = null,
    val num: Boolean = false,
) {
    val fixable: Boolean get() = kind != FindKind.TYPED && kind != FindKind.UNKNOWN
    val advised: Boolean get() = fixable && kind != FindKind.SKIP
}

data class CompareReport(val macro: Macro, val matched: Int, val total: Int, val findings: List<Finding>)

internal object ReplayCompare {
    private const val SAMPLE = 40

    fun run(macro: Macro, again: Macro): CompareReport {
        val left = usable(macro)
        val right = usable(again)
        val pairs = align(left, right)
        val findings = mutableListOf<Finding>()
        pairs.forEachIndexed { at, pair ->
            val earlier = pairs.take(at)
            findings += fields(pair, earlier, macro, again)
            findings += path(pair, earlier)
            rule(pair)?.let { findings += it }
        }
        val seen = pairs.map { it.request.id }.toSet()
        if (pairs.isNotEmpty()) left.filter { it.id !in seen }.forEach { findings += Finding(FindKind.SKIP, it.id) }
        return CompareReport(macro, pairs.size, left.size, findings)
    }

    fun apply(macro: Macro, chosen: List<Finding>): Macro {
        var out = macro
        chosen.filter { it.fixable }.forEach { finding ->
            out = when (finding.kind) {
                FindKind.SKIP -> ReplayReqOps.setEnabled(out, finding.id, false)
                FindKind.RULE -> ReplayDynOps.setReqRule(out, finding.id, finding.source)
                else -> bind(out, finding)
            }
        }
        return out
    }

    private fun usable(macro: Macro): List<ReplayReq> =
        macro.reqs.filter { it.enabled && it.data.optBoolean("ok", true) && !ReplayDyn.isFrame(it.data) }

    private fun align(left: List<ReplayReq>, right: List<ReplayReq>): List<Exchange> {
        val a = left.map { ReplayCompareFields.shape(it) }
        val b = right.map { ReplayCompareFields.shape(it) }
        val size = Array(a.size + 1) { IntArray(b.size + 1) }
        for (i in a.indices.reversed()) for (j in b.indices.reversed()) {
            size[i][j] = if (a[i] == b[j]) size[i + 1][j + 1] + 1 else maxOf(size[i + 1][j], size[i][j + 1])
        }
        val out = mutableListOf<Exchange>()
        var i = 0
        var j = 0
        while (i < a.size && j < b.size) {
            if (a[i] == b[j]) {
                out += Exchange(left[i++], right[j++])
            } else if (size[i + 1][j] >= size[i][j + 1]) {
                i++
            } else {
                j++
            }
        }
        return out
    }

    private fun fields(pair: Exchange, earlier: List<Exchange>, macro: Macro, again: Macro): List<Finding> {
        val other = ReplayCompareFields.of(pair.other).associateBy { it.where to it.name }
        val kept = ReplayDynOps.varyList(pair.request).map { it.optString("w") to it.optString("n") }.toSet()
        return ReplayCompareFields.of(pair.request).filter { (it.where to it.name) !in kept }.mapNotNull { field ->
            val twin = other[field.where to field.name]
            when {
                twin == null -> adopt(pair, field, earlier)
                twin.value == field.value -> null
                else -> judge(pair.request.id, field, twin.value, earlier, typed(macro, field.value) && typed(again, twin.value))
            }
        }
    }

    private fun judge(id: Int, field: Field, second: String, earlier: List<Exchange>, typed: Boolean): Finding {
        val base = Finding(FindKind.UNKNOWN, id, field.where, field.name, field.value.take(SAMPLE), second.take(SAMPLE), num = field.num)
        if (typed) return base.copy(kind = FindKind.TYPED)
        ReplayCompareLink.fromResponse(field.name, field.value, second, earlier)?.let { return base.copy(kind = FindKind.LINK, source = it) }
        ReplayCompareLink.generated(field.name, field.value, second)?.let { return base.copy(kind = FindKind.GENERATE, source = it) }
        return base
    }

    private fun adopt(pair: Exchange, field: Field, earlier: List<Exchange>): Finding? {
        val list = pair.other.data.optJSONArray("b") ?: return null
        val item = (0 until list.length()).mapNotNull { list.optJSONObject(it) }
            .firstOrNull { it.optString("w") == field.where && it.optString("n") == field.name } ?: return null
        val source = JSONObject(item.optJSONObject("s")?.toString() ?: return null)
        if (source.optInt("man") == 1 || source.optString("k") == "inc") return null
        if (source.optString("k") == "resp") {
            val from = earlier.firstOrNull { it.other.id == source.optInt("i") } ?: return null
            source.put("i", from.request.id)
        }
        return Finding(FindKind.ADOPT, pair.request.id, field.where, field.name, field.value.take(SAMPLE), source = source, num = field.num)
    }

    private fun path(pair: Exchange, earlier: List<Exchange>): List<Finding> {
        val a = ReplayCompareFields.segments(pair.request)
        val b = ReplayCompareFields.segments(pair.other)
        if (a.size != b.size) return emptyList()
        return a.indices.filter { a[it] != b[it] }.map { at ->
            val field = Field("p", at.toString(), a[at])
            judge(pair.request.id, field, b[at], earlier, false)
        }
    }

    private fun rule(pair: Exchange): Finding? {
        val data = pair.request.data
        if (data.has("ex") || data.has("sk")) return null
        val first = ReplayRule.suggest(data.optString("pv")) ?: return null
        val second = ReplayRule.suggest(pair.other.data.optString("pv")) ?: return null
        if (first.optString("p") != second.optString("p") || first.optString("v") != second.optString("v")) return null
        if (first.optString("p") == "message") return null
        return Finding(FindKind.RULE, pair.request.id, name = first.optString("p"), first = first.optString("v"), source = first)
    }

    private fun typed(macro: Macro, value: String): Boolean =
        macro.steps.any { it.type == "input" && it.data.optString("v") == value }

    private fun bind(macro: Macro, finding: Finding): Macro {
        val source = finding.source ?: return macro
        val req = macro.reqs.firstOrNull { it.id == finding.id } ?: return macro
        val data = JSONObject(req.data.toString())
        val item = JSONObject().put("w", finding.where).put("n", finding.name).put("s", JSONObject(source.toString()))
        if (finding.num) item.put("num", true)
        val binds = data.optJSONArray("b") ?: JSONArray()
        if (binds.length() >= ReplayReqClean.MAX_BINDINGS) return macro
        data.put("b", binds.put(item))
        if (finding.where == "m") data.put("bd", withoutPart(data.optString("bd"), finding.name))
        if (source.optString("k") == "resp") {
            data.put("dep", JSONArray((ReplayReqOps.deps(req) + source.optInt("i")).distinct()))
        }
        return ReplayReqOps.withReqs(macro, macro.reqs.map { if (it.id == req.id) ReplayReq(data) else it })
    }

    private fun withoutPart(text: String, name: String): String {
        val list = ReplayCompareFields.parse(text) as? JSONArray ?: return text
        val out = JSONArray()
        for (at in 0 until list.length()) if (list.optJSONArray(at)?.optString(0) != name) out.put(list.get(at))
        return out.toString()
    }
}
