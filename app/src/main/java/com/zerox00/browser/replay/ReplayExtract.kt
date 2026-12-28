package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal data class SendField(val where: String, val name: String)

internal data class ExtractRule(val from: Int, val path: String, val before: String, val after: String, val pick: String)

internal object ReplayExtract {
    val PICKS = listOf("first", "last", "random")
    private const val MAX_FIELDS = 40

    fun fields(req: ReplayReq): List<SendField> {
        val bound = ReplayReqOps.bindingViews(req).map { SendField(it.where, it.name) }
        val all = bound + query(req.url) + body(req.data.optString("bk"), req.data.optString("bd"))
        return all.filter { it.where in setOf("q", "j", "f", "m") && !ReplayReqClean.secretName(it.name) }.distinct().take(MAX_FIELDS)
    }

    fun valid(req: ReplayReq, field: SendField, rule: ExtractRule): Boolean =
        rule.from in 0 until req.id && rule.pick in PICKS && (rule.path.isNotBlank() || rule.before.isNotEmpty()) &&
            !ReplayReqClean.secretName(field.name)

    fun set(macro: Macro, id: Int, field: SendField, rule: ExtractRule): Macro {
        val req = macro.reqs.firstOrNull { it.id == id } ?: return macro
        if (!valid(req, field, rule)) return macro
        val source = JSONObject().put("k", "resp").put("i", rule.from).put("pk", rule.pick)
        if (rule.path.isNotBlank()) source.put("p", rule.path.trim())
        if (rule.before.isNotEmpty()) source.put("bf", rule.before).put("af", rule.after)
        val data = JSONObject(req.data.toString())
        val binds = others(data, field)
        binds.put(JSONObject().put("w", field.where).put("n", field.name).put("s", source))
        data.put("b", binds)
        if (field.where == "m") data.put("bd", withoutPart(data.optString("bd"), field.name))
        data.put("dep", JSONArray((ReplayReqOps.deps(req) + rule.from).distinct()))
        return ReplayReqOps.withReqs(macro, macro.reqs.map { if (it.id == id) ReplayReq(data) else it })
    }

    private fun others(data: JSONObject, field: SendField): JSONArray {
        val old = data.optJSONArray("b")
        val out = JSONArray()
        for (at in 0 until (old?.length() ?: 0)) {
            val item = old?.optJSONObject(at) ?: continue
            if (item.optString("w") != field.where || item.optString("n") != field.name) out.put(item)
        }
        return out
    }

    private fun query(url: String): List<SendField> =
        url.substringAfter('?', "").split('&').filter { it.isNotEmpty() }
            .map { SendField("q", ReplayReqClean.decode(it.substringBefore('='))) }

    private fun body(kind: String, text: String): List<SendField> = try {
        when (kind) {
            "json" -> leaves(JSONObject(text), "").map { SendField("j", it) }
            "form" -> text.split('&').filter { it.isNotEmpty() }.map { SendField("f", ReplayReqClean.decode(it.substringBefore('='))) }
            "multi" -> parts(JSONArray(text)).map { SendField("m", it) }
            else -> emptyList()
        }
    } catch (e: JSONException) {
        emptyList()
    }

    private fun leaves(node: JSONObject, prefix: String): List<String> = node.keys().asSequence().toList().flatMap { key ->
        val child = node.opt(key)
        if (child is JSONObject) leaves(child, "$prefix$key.") else listOf(prefix + key)
    }

    private fun parts(list: JSONArray): List<String> = (0 until list.length()).mapNotNull { list.optJSONArray(it)?.optString(0) }

    private fun withoutPart(text: String, name: String): String = try {
        val list = JSONArray(text)
        val out = JSONArray()
        for (at in 0 until list.length()) if (list.optJSONArray(at)?.optString(0) != name) out.put(list.get(at))
        out.toString()
    } catch (e: JSONException) {
        text
    }
}
