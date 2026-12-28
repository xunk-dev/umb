package com.zerox00.browser.replay

import com.zerox00.browser.web.SiteFamily
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URISyntaxException

internal object ReplayReqJson {
    private const val MAX_PREVIEW = 2000
    private val PAY = Regex("checkout|payment|billing|/pay(/|\$)", RegexOption.IGNORE_CASE)
    private val ALGS = setOf("md5", "sha1", "sha256", "sha384", "sha512")
    private val ENC = setOf("hex", "b64", "b64u")

    fun record(raw: JSONObject, index: Int, g: ReqGuard): ReplayReq = ReplayReq(clean(raw, g, index, false))

    fun stored(array: JSONArray?): List<ReplayReq> = list(array, ReqGuard(null, ""), false)

    fun imported(array: JSONArray?, g: ReqGuard): List<ReplayReq> = list(array, g, true)

    fun encode(reqs: List<ReplayReq>, bodies: Boolean): JSONArray {
        val out = JSONArray()
        reqs.forEach { req ->
            val copy = JSONObject(req.data.toString())
            if (!bodies) {
                copy.remove("bd")
                copy.remove("pv")
            }
            out.put(copy)
        }
        return out
    }

    fun block(data: JSONObject, why: String) {
        if (data.optBoolean("ok", true)) data.put("ok", false).put("why", why.take(30))
    }

    fun oversize(req: ReplayReq): ReplayReq {
        val copy = JSONObject(req.data.toString())
        copy.remove("bd")
        copy.remove("pv")
        block(copy, "big")
        return ReplayReq(copy)
    }

    fun size(req: ReplayReq): Int = req.data.optString("bd").length

    fun pays(req: ReplayReq): Boolean = PAY.containsMatchIn(path(req.url)) || PAY.containsMatchIn(path(req.data.optString("page")))

    fun host(url: String): String = SiteFamily.hostOf(url)

    fun path(url: String): String = try {
        URI(url).path.orEmpty()
    } catch (e: URISyntaxException) {
        ""
    }

    private fun list(array: JSONArray?, g: ReqGuard, imported: Boolean): List<ReplayReq> {
        val count = minOf(array?.length() ?: 0, ReplayOps.MAX_REQ)
        return (0 until count).map { ReplayReq(clean(array?.optJSONObject(it) ?: JSONObject(), g, it, imported)) }
    }

    private fun clean(raw: JSONObject, g: ReqGuard, index: Int, imported: Boolean): JSONObject {
        val out = head(raw, g, index)
        val binds = ReplayReqClean.bindings(raw.optJSONArray("b"), g)
        val url = ReplayReqClean.url(raw.optString("u"), binds, ReplayDyn.isFrame(raw))
        out.put("u", url.orEmpty())
        out.put("h", ReplayReqClean.headers(raw.optJSONObject("h"), binds))
        shape(out, raw, binds, url)
        out.put("b", JSONArray(binds))
        extras(out, raw, g, index)
        out.put("on", raw.optBoolean("on", true) && !imported)
        guard(out, raw, g, url)
        return out
    }

    private fun head(raw: JSONObject, g: ReqGuard, index: Int): JSONObject {
        val out = JSONObject()
            .put("id", index)
            .put("m", raw.optString("m").uppercase().take(8))
            .put("s", raw.optInt("s"))
            .put("ms", raw.optInt("ms"))
            .put("d", raw.optInt("d").coerceIn(0, ReplayOps.MAX_DELAY))
            .put("ct", raw.optString("ct").take(120))
            .put("pv", raw.optString("pv").take(MAX_PREVIEW))
            .put("c", raw.optInt("c", -1).coerceAtLeast(-1))
            .put("ca", raw.optString("ca").take(8))
            .put("ini", raw.optString("ini").take(8))
        val page = raw.optString("page")
        out.put("page", if (ReplayOps.isWeb(page) && page.length <= 2000 && g.allows(page)) page else g.page)
        return out
    }

    private fun shape(out: JSONObject, raw: JSONObject, binds: MutableList<JSONObject>, url: String?) {
        val kind = raw.optString("bk", "none").takeIf { it in setOf("none", "json", "form", "text", "multi") } ?: "none"
        out.put("bk", kind)
        if (url == null) ReplayReqJson.block(out, "url")
        if (!raw.optBoolean("ok", true)) block(out, raw.optString("why", "binary"))
        if (kind == "none") return
        val body = raw.optString("bd")
        when {
            !raw.has("bd") -> block(out, "nobody")
            body.length > ReplayOps.MAX_BODY -> block(out, "big")
            else -> out.put("bd", ReplayReqBody.clean(kind, body, binds))
        }
    }

    private fun extras(out: JSONObject, raw: JSONObject, g: ReqGuard, index: Int) {
        listOf("nat", "cant", "skip").forEach { key ->
            val text = raw.optString(key).take(60)
            if (text.isNotEmpty()) out.put(key, text)
        }
        if (raw.optBoolean("sens")) out.put("sens", true)
        sign(raw.optJSONObject("sig"), g)?.let { out.put("sig", it) }
        val dep = raw.optJSONArray("dep")
        val ids = (0 until (dep?.length() ?: 0)).map { dep?.optInt(it, -1) ?: -1 }.filter { it in 0 until index }.distinct()
        if (ids.isNotEmpty()) out.put("dep", JSONArray(ids))
        raw.optJSONObject("sk")?.takeIf { it.opt("p") is String }?.let { out.put("sk", JSONObject().put("p", it.getString("p").take(200)).put("v", it.opt("v"))) }
        raw.optJSONObject("gq")?.let { out.put("gq", queries(it)) }
        ReplayRule.clean(raw.optJSONObject("ex"))?.let { out.put("ex", it) }
        ReplayBranch.clean(raw.optJSONObject("br"), index)?.let { out.put("br", it) }
        ReplayDyn.keep(out, raw)
    }

    private fun queries(raw: JSONObject): JSONObject {
        val full = JSONObject()
        raw.optJSONObject("full")?.let { map ->
            map.keys().asSequence().take(20).filter { it.toIntOrNull() != null }.forEach { full.put(it, map.optString(it).take(8000)) }
        }
        return JSONObject().put("pq", 1).put("full", full)
    }

    private fun sign(raw: JSONObject?, g: ReqGuard): JSONObject? {
        val f = raw?.optJSONObject("f") ?: return null
        val parts = f.optJSONArray("p")
        val ok = raw.optString("w") in setOf("q", "h", "j", "f", "m") && raw.optString("n").length in 1..200 &&
            f.optString("a") in ALGS && f.optString("e") in ENC && parts != null && parts.length() in 1..3
        if (!ok) return null
        val names = (0 until parts!!.length()).map { parts.optString(it).take(40) }
        val formula = JSONObject().put("a", f.optString("a")).put("p", JSONArray(names)).put("sp", f.optString("sp").take(2))
            .put("e", f.optString("e")).put("up", f.optInt("up")).put("pd", f.optInt("pd"))
        if (f.has("k")) formula.put("k", ReplayReqClean.source(f.optJSONObject("k"), g) ?: return null)
        return JSONObject().put("w", raw.optString("w")).put("n", raw.optString("n")).put("f", formula)
    }

    private fun guard(out: JSONObject, raw: JSONObject, g: ReqGuard, url: String?) {
        if (url != null && !g.allows(url)) {
            block(out, "foreign")
            out.put("on", false)
        }
        val page = out.optString("page")
        if (PAY.containsMatchIn(path(url.orEmpty())) || PAY.containsMatchIn(path(page))) block(out, "payment")
        if (raw.has("sig") && !out.has("sig")) block(out, "sign")
    }
}
