package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

internal data class Field(val where: String, val name: String, val value: String, val num: Boolean = false)

internal object ReplayCompareFields {
    private val ID_SEGMENT = Regex("^(\\d+|[0-9a-fA-F]{8}-[0-9a-fA-F-]{27}|[0-9a-fA-F]{16,}|(?=[A-Za-z_-]*\\d)[A-Za-z0-9_-]{10,})$")
    private const val MAX_FIELDS = 200

    fun segments(req: ReplayReq): List<String> = ReplayReqOps.path(req).split('/')

    fun shape(req: ReplayReq): String {
        val path = segments(req).joinToString("/") { if (ID_SEGMENT.matches(it)) "*" else it }
        return req.method + " " + ReplayReqOps.host(req) + path + " " + operation(req)
    }

    fun idLike(segment: String): Boolean = ID_SEGMENT.matches(segment)

    fun of(req: ReplayReq): List<Field> {
        val d = req.data
        val all = pairs("q", req.url.substringAfter('?', ""), false) + headers(d.optJSONObject("h")) + body(d.optString("bk"), d.optString("bd"))
        return all.groupBy { it.where to it.name }.values.filter { it.size == 1 }.map { it.first() }
            .filter { it.value.isNotEmpty() && !ReplayReqClean.secretName(it.name) }.take(MAX_FIELDS)
    }

    fun parse(text: String): Any? = try {
        JSONTokener(text).nextValue().takeIf { it is JSONObject || it is JSONArray }
    } catch (e: JSONException) {
        null
    }

    fun leaves(node: Any?, path: String = "", out: MutableList<Field> = mutableListOf()): List<Field> {
        if (out.size >= MAX_FIELDS) return out
        when (node) {
            is JSONObject -> node.keys().asSequence().toList().filter { '.' !in it }.forEach { leaves(node.opt(it), join(path, it), out) }
            is JSONArray -> (0 until node.length()).forEach { leaves(node.opt(it), join(path, it.toString()), out) }
            is String -> out += Field("j", path, node)
            is Number -> out += Field("j", path, node.toString(), true)
        }
        return out
    }

    private fun join(path: String, key: String): String = if (path.isEmpty()) key else "$path.$key"

    private fun operation(req: ReplayReq): String {
        val root = parse(req.data.optString("bd")) as? JSONObject
        return root?.optString("operationName").orEmpty()
    }

    private fun headers(raw: JSONObject?): List<Field> = raw?.keys()?.asSequence()?.toList().orEmpty()
        .filter { it.startsWith("x-") && it != "x-requested-with" }
        .map { Field("h", it, raw?.optString(it).orEmpty()) }

    private fun pairs(where: String, text: String, form: Boolean): List<Field> = text.split('&').filter { it.isNotEmpty() }.map {
        val name = it.substringBefore('=')
        val value = it.substringAfter('=', "")
        Field(where, decode(name, form), decode(value, true))
    }

    private fun decode(text: String, plus: Boolean): String = ReplayReqClean.decode(if (plus) text else text.replace("+", "%2B"))

    private fun body(kind: String, text: String): List<Field> = when (kind) {
        "json" -> leaves(parse(text))
        "form" -> pairs("f", text, true)
        "multi" -> parts(parse(text) as? JSONArray)
        else -> emptyList()
    }

    private fun parts(list: JSONArray?): List<Field> = (0 until (list?.length() ?: 0)).mapNotNull { at ->
        val pair = list?.optJSONArray(at)
        val value = pair?.opt(1) as? String
        if (pair == null || value == null) null else Field("m", pair.optString(0), value)
    }
}
