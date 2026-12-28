package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal object ReplayJson {
    private const val FORMAT = "0x00-replay"
    private const val VERSION = 2
    private const val MAX_TEXT = 2000
    private const val MAX_SEL = 4000
    private const val MAX_GAP = 10_000
    private val KEYS = listOf("t", "d", "sel", "v", "vi", "vt", "k", "m", "x", "y", "url")

    fun encode(macros: List<Macro>, bodies: Boolean = false): String {
        val list = JSONArray()
        macros.forEach { macro ->
            val one = encodeOne(macro, true)
            if (macro.reqs.isNotEmpty()) one.put("reqs", ReplayReqJson.encode(macro.reqs, bodies))
            list.put(one)
        }
        return JSONObject().put("format", FORMAT).put("version", VERSION).put("macros", list).toString(2)
    }

    fun encodeOne(macro: Macro, withNet: Boolean): JSONObject {
        val steps = JSONArray()
        macro.steps.forEach { steps.put(it.data) }
        val out = JSONObject()
            .put("id", macro.id).put("host", macro.host).put("name", macro.name).put("startUrl", macro.startUrl)
            .put("trusted", macro.trusted).put("created", macro.created)
            .put("hosts", JSONArray(macro.hosts.toList())).put("steps", steps)
            .put("kind", macro.kind.name).put("rc", macro.reqs.size.coerceAtLeast(macro.reqCount))
            .put("gap", macro.minGap).put("skipped", JSONArray(macro.skipped.toList())).put("ws", macro.ws)
        macro.loop?.let { out.put("loop", it) }
        if (withNet) out.put("net", netJson(macro.net))
        return out
    }

    fun netJson(net: List<NetEntry>): JSONArray {
        val out = JSONArray()
        net.forEach { out.put(JSONObject().put("m", it.method).put("u", it.url).put("s", it.status).put("ms", it.ms)) }
        return out
    }

    fun decode(text: String, bases: Set<String>? = null): List<Macro>? = try {
        val root = JSONObject(text)
        if (root.optString("format") != FORMAT || root.optInt("version") > VERSION) {
            null
        } else {
            val list = root.getJSONArray("macros")
            (0 until list.length()).mapNotNull { decodeOne(list.getJSONObject(it), bases) }
        }
    } catch (e: JSONException) {
        null
    }

    fun decodeOne(o: JSONObject, bases: Set<String>? = null): Macro? {
        val start = o.optString("startUrl")
        if (!ReplayOps.isWeb(start)) return null
        val raw = o.optJSONArray("steps") ?: return null
        val steps = (0 until minOf(raw.length(), ReplayOps.MAX_STEPS)).mapNotNull { raw.optJSONObject(it)?.let(::cleanStep) }
        val reqs = readReqs(o.optJSONArray("reqs"), bases, start)
        if (steps.isEmpty() && reqs.isEmpty() && o.optInt("rc") == 0) return null
        val kind = if (o.optString("kind") == MacroKind.REQUESTS.name) MacroKind.REQUESTS else MacroKind.UI
        val size = if (kind == MacroKind.REQUESTS) maxOf(reqs.size, o.optInt("rc").coerceIn(0, ReplayOps.MAX_REQ)) else steps.size
        return Macro(
            id = o.optString("id"),
            host = o.optString("host").take(120),
            name = o.optString("name").trim().take(ReplayOps.MAX_NAME).ifEmpty { "Macro" },
            startUrl = start.take(MAX_TEXT),
            steps = steps,
            net = readNet(o.optJSONArray("net")),
            hosts = readHosts(o.optJSONArray("hosts")),
            trusted = o.optBoolean("trusted"),
            created = o.optLong("created"),
            kind = kind,
            reqs = reqs,
            reqCount = maxOf(reqs.size, o.optInt("rc").coerceIn(0, ReplayOps.MAX_REQ)),
            skipped = readHosts(o.optJSONArray("skipped")),
            minGap = o.optInt("gap", ReplayOps.DEFAULT_GAP).coerceIn(0, MAX_GAP),
            loop = ReplayDyn.loop(o.optJSONObject("loop"), size, bases != null),
            ws = bases == null && o.optBoolean("ws") && reqs.any { ReplayDyn.isFrame(it.data) },
        )
    }

    fun readReqs(array: JSONArray?, bases: Set<String>?, start: String): List<ReplayReq> = when {
        array == null -> emptyList()
        bases == null -> ReplayReqJson.stored(array)
        else -> ReplayReqJson.imported(array, ReqGuard(bases, start))
    }

    fun reqsJson(reqs: List<ReplayReq>): JSONArray = ReplayReqJson.encode(reqs, true)

    fun readNet(array: JSONArray?): List<NetEntry> {
        if (array == null) return emptyList()
        return (0 until minOf(array.length(), ReplayOps.MAX_NET)).mapNotNull { at ->
            array.optJSONObject(at)?.let { NetEntry(it.optString("m").take(10), it.optString("u").take(200), it.optInt("s"), it.optInt("ms")) }
        }
    }

    fun cleanStep(raw: JSONObject): ReplayStep? {
        if (raw.optString("t") !in ReplayOps.TYPES) return null
        val out = JSONObject()
        KEYS.filter { raw.has(it) && !raw.isNull(it) }.forEach { out.put(it, raw.get(it)) }
        out.put("d", out.optInt("d").coerceIn(0, ReplayOps.MAX_DELAY))
        ReplayPool.values(raw).takeIf { it.isNotEmpty() }?.let { out.put("pl", JSONArray(it)) }
        if (raw.optBoolean("rn")) out.put("rn", true)
        ReplayDyn.wait(raw.optJSONObject("wu"))?.let { out.put("wu", it) }
        ReplayDyn.cond(raw.optJSONObject("cd"))?.let { out.put("cd", it) }
        if (out.has("sel") && (out.optJSONObject("sel") == null || out.getJSONObject("sel").toString().length > MAX_SEL)) return null
        if (out.optString("v").length > MAX_TEXT || out.optString("url").length > MAX_TEXT) return null
        if (out.optString("t") == "nav" && !ReplayOps.isWeb(out.optString("url"))) return null
        return ReplayStep(out)
    }

    private fun readHosts(array: JSONArray?): Set<String> {
        if (array == null) return emptySet()
        return (0 until minOf(array.length(), 50)).map { array.optString(it).lowercase().take(120) }.filter { it.isNotEmpty() }.toSet()
    }
}
