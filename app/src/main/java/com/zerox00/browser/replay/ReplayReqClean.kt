package com.zerox00.browser.replay

import com.zerox00.browser.web.SiteFamily
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder

internal class ReqGuard(val bases: Set<String>?, val page: String) {
    fun allows(url: String): Boolean = bases == null || SiteFamily.allows(bases, SiteFamily.hostOf(url))
}

internal object ReplayReqClean {
    const val MAX_BINDINGS = 60
    private const val META_CHARS = ".*+?^\$(){}|[]\\/"
    private const val HTML_TAIL = """([A-Za-z0-9_\-.=+/%]{8,})"""
    private val WHERES = setOf("q", "h", "j", "f", "m", "p")
    private val KINDS = setOf("meta", "cookie", "input", "resp", "ls", "ss", "html", "gen", "inc", "dom")
    private val GENS = setOf("s", "ms", "iso", "http", "uuid", "tmpl", "ulid", "nano", "b64", "hex")
    private val STR = mapOf("n" to 200, "p" to 200, "h" to 100, "key" to 500, "pre" to 12, "a" to 40, "t" to 80, "f" to 8, "bf" to 100, "af" to 100, "pk" to 8)
    private val NUM = listOf("i", "st", "v0", "l", "pd", "fr", "man")
    private val SMALL = setOf("i", "l", "pd", "fr", "man")
    private val FORBID = Regex("^(cookie|set-cookie|host|origin|referer|user-agent|content-length|connection|accept-encoding)$|^sec-")
    private val ALLOW = Regex("^(accept|accept-language|content-type|x-requested-with|cache-control|pragma)$|^x-[a-z0-9\\-]+$")
    private val AUTH = Regex("^(authorization|proxy-authorization)$")
    private val TEMPLATE = Regex("^[0-9a-fA-F{}\\-]{1,80}$")
    private val QUERY = Regex("^(token|key|sig|auth|session|code)$|token$|[_-]key$|secret", RegexOption.IGNORE_CASE)
    private val TOKENISH = Regex("csrf|xsrf|token|nonce|authenticity|signature|^sig$|^sign$|hmac|auth|session", RegexOption.IGNORE_CASE)
    private val SECRET = Regex(
        "pass|pwd|secret|card|cc-|cvv|cvc|csc|iban|expir|otp|2fa|ssn|routing|security.?code|payment|billing|(^|[^a-z])pin([^a-z]|\$)",
        RegexOption.IGNORE_CASE,
    )

    fun manual(where: String, name: String): JSONObject =
        JSONObject().put("w", where).put("n", name.take(200)).put("s", manualSource(name))

    fun addManual(binds: MutableList<JSONObject>, where: String, name: String) {
        if (binds.none { it.optString("w") == where && it.optString("n") == name } && binds.size < MAX_BINDINGS) {
            binds += manual(where, name)
        }
    }

    fun hasBinding(binds: List<JSONObject>, where: String, name: String): Boolean =
        binds.any { it.optString("w") == where && it.optString("n") == name }

    fun secretName(name: String): Boolean = SECRET.containsMatchIn(name)

    fun risky(name: String, value: Any?): Boolean {
        if (value == null || value == JSONObject.NULL || value is Boolean) return false
        val text = value.toString()
        if (text.isEmpty()) return false
        return SECRET.containsMatchIn(name) || (value is String && text.length >= 8 && TOKENISH.containsMatchIn(name))
    }

    fun decode(text: String): String = try {
        URLDecoder.decode(text, "UTF-8")
    } catch (e: IllegalArgumentException) {
        text
    }

    fun url(raw: String, binds: MutableList<JSONObject>, socket: Boolean = false): String? {
        val clean = raw.substringBefore('#')
        if (!(ReplayOps.isWeb(clean) || (socket && ReplayDyn.isSocket(clean))) || clean.length > 2000) return null
        val head = clean.substringBefore('?')
        val query = if ('?' in clean) clean.substringAfter('?') else ""
        val keep = query.split('&').filter { it.isNotEmpty() }.filter { part ->
            val name = decode(part.substringBefore('='))
            val hidden = QUERY.containsMatchIn(name) || SECRET.containsMatchIn(name)
            if (hidden) addManual(binds, "q", name)
            !hidden
        }
        return if (keep.isEmpty()) head else head + "?" + keep.joinToString("&")
    }

    fun headers(raw: JSONObject?, binds: MutableList<JSONObject>): JSONObject {
        val out = JSONObject()
        val keys = raw?.keys()?.asSequence()?.toList().orEmpty()
        keys.forEach { key ->
            val name = key.lowercase()
            val value = raw?.optString(key).orEmpty()
            if (AUTH.matches(name)) {
                addManual(binds, "h", name)
            } else if (ALLOW.matches(name) && value.length <= 512) {
                if (risky(name, value)) addManual(binds, "h", name) else out.put(name, value)
            }
        }
        return out
    }

    fun bindings(array: JSONArray?, g: ReqGuard): MutableList<JSONObject> {
        val out = mutableListOf<JSONObject>()
        for (at in 0 until minOf(array?.length() ?: 0, MAX_BINDINGS)) {
            val raw = array?.optJSONObject(at) ?: continue
            val where = raw.optString("w")
            val name = if (where == "h") raw.optString("n").lowercase() else raw.optString("n")
            if (where !in WHERES || name.isEmpty() || name.length > 200) continue
            if (where == "h" && FORBID.containsMatchIn(name)) continue
            val item = JSONObject().put("w", where).put("n", name).put("s", source(raw.optJSONObject("s"), g) ?: manualSource(name))
            if (raw.optBoolean("num")) item.put("num", true)
            out += item
        }
        return out
    }

    fun source(raw: JSONObject?, g: ReqGuard): JSONObject? {
        if (raw == null) return null
        val kind = raw.optString("k")
        if (kind !in KINDS) return null
        val out = JSONObject().put("k", kind)
        STR.forEach { (key, max) -> if (raw.opt(key) is String) out.put(key, raw.getString(key).take(max)) }
        NUM.filter { raw.has(it) && !raw.isNull(it) }.forEach { out.put(it, raw.optLong(it).coerceIn(-capOf(it), capOf(it))) }
        return if (complete(out, raw, g)) out else null
    }

    fun htmlOk(re: String): Boolean {
        if (re.length > 160 || !re.endsWith(HTML_TAIL)) return false
        val prefix = re.removeSuffix(HTML_TAIL)
        return prefix.length <= 100 && prefix.replace(Regex("\\\\."), "").none { it in META_CHARS }
    }

    private fun manualSource(name: String): JSONObject = JSONObject().put("k", "input").put("n", name.take(200)).put("man", 1)

    private fun capOf(key: String): Long = if (key in SMALL) 512L else 1_000_000_000_000L

    private fun complete(out: JSONObject, raw: JSONObject, g: ReqGuard): Boolean = when (out.getString("k")) {
        "meta", "cookie", "input", "ls", "ss" -> out.has("n")
        "dom" -> out.has("n") && out.has("a")
        "resp" -> out.has("i") && (out.has("h") || out.has("p") || out.has("bf")) && keepUrl(out, raw, g)
        "html" -> raw.opt("re") is String && htmlOk(raw.getString("re")) && out.put("re", raw.getString("re")).has("re")
        "gen" -> out.optString("f") in GENS && (out.optString("f") != "tmpl" || TEMPLATE.matches(out.optString("t")))
        else -> out.has("key") && out.has("st")
    }

    private fun keepUrl(out: JSONObject, raw: JSONObject, g: ReqGuard): Boolean {
        val link = raw.opt("u") as? String
        if (link != null && link.length <= 300 && ReplayOps.isWeb(link) && g.allows(link)) out.put("u", link)
        return true
    }
}
