package com.zerox00.browser.proxycheck

internal class ParsedList(val entries: List<ProxyEntry>, val skipped: Int, val duplicates: Int)

internal object ProxyListParser {
    const val MAX_ENTRIES = 200_000
    private const val MAX_LINE = 600
    private val SPLIT = Regex("[\\s,;|\"'<>]+")
    private val SCHEME = Regex("^([A-Za-z0-9]+)://(.+)$")

    fun parse(text: String): ParsedList {
        val clean = text.replace("\u0000", "").trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        val json = if (looksLikeJson(clean)) ProxyJson.extract(clean) else null
        if (json != null) return unique(json, 0)
        var skipped = 0
        val raw = ArrayList<ProxyEntry>()
        for (line in clean.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) continue
            val found: List<ProxyEntry> = if (trimmed.length > MAX_LINE) emptyList() else lineEntries(trimmed)
            if (found.isEmpty()) skipped++ else raw.addAll(found)
            if (raw.size > MAX_ENTRIES * 2) break
        }
        return unique(raw, skipped)
    }

    fun lineEntries(line: String): List<ProxyEntry> {
        val tokens = SPLIT.split(line).filter { it.isNotEmpty() }
        var hint: ProxyKind? = null
        val found = ArrayList<ProxyEntry>()
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            val word = ProxyKind.fromWord(token)
            val entry = if (word == null) fromToken(token) else null
            if (word != null) {
                hint = word
            } else if (entry != null) {
                found.add(entry)
            } else if (i + 1 < tokens.size && ProxyTokens.isHost(token) && ProxyTokens.isPort(tokens[i + 1])) {
                found.add(ProxyEntry(null, ProxyTokens.canon(token), tokens[i + 1].toInt()))
                i++
            }
            i++
        }
        val chosen = hint ?: return found
        return found.map { if (it.kind == null) it.withKind(chosen) else it }
    }

    private fun looksLikeJson(text: String): Boolean {
        if (text.startsWith("{")) return true
        if (!text.startsWith("[")) return false
        val next = text.drop(1).trimStart().firstOrNull() ?: return false
        return next in "{\"[]"
    }

    private fun unique(list: List<ProxyEntry>, skipped: Int): ParsedList {
        val seen = HashSet<String>()
        val out = ArrayList<ProxyEntry>()
        for (entry in list) {
            if (out.size >= MAX_ENTRIES) break
            if (seen.add(entry.key)) out.add(entry)
        }
        return ParsedList(out, skipped, list.size - out.size)
    }

    private fun fromToken(token: String): ProxyEntry? {
        val match = SCHEME.matchEntire(token) ?: return fromBody(token, null, false)
        val kind = ProxyKind.fromWord(match.groupValues[1]) ?: return null
        return fromBody(match.groupValues[2].trimEnd('/'), kind, true)
    }

    private fun fromBody(body: String, kind: ProxyKind?, url: Boolean): ProxyEntry? {
        val at = body.lastIndexOf('@')
        if (at >= 0) return withLogin(body.substring(0, at), body.substring(at + 1), kind, url)
        val plain = ProxyTokens.endpoint(body)
        if (plain != null) return ProxyEntry(kind, plain.first, plain.second)
        return colonForm(body, kind)
    }

    private fun withLogin(left: String, right: String, kind: ProxyKind?, url: Boolean): ProxyEntry? {
        val tail = ProxyTokens.endpoint(right)
        val place = tail ?: ProxyTokens.endpoint(left) ?: return null
        val login = if (tail != null) left else right
        val cut = login.indexOf(':')
        val user = if (cut < 0) login else login.substring(0, cut)
        val pass = if (cut < 0) "" else login.substring(cut + 1)
        val decode: (String) -> String = { if (url) Percent.decode(it) else it }
        return ProxyEntry(kind, place.first, place.second, decode(user), decode(pass))
    }

    private fun colonForm(body: String, kind: ProxyKind?): ProxyEntry? {
        val parts = body.split(':')
        if (parts.size < 4) return null
        val head = ProxyTokens.pair(parts[0], parts[1])
        if (head != null) return ProxyEntry(kind, head.first, head.second, parts[2], parts.drop(3).joinToString(":"))
        if (parts.size != 4) return null
        val tail = ProxyTokens.pair(parts[2], parts[3]) ?: return null
        return ProxyEntry(kind, tail.first, tail.second, parts[0], parts[1])
    }
}
