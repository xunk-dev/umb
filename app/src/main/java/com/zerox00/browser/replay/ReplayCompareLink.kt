package com.zerox00.browser.replay

import org.json.JSONObject

internal class Exchange(val request: ReplayReq, val other: ReplayReq)

internal object ReplayCompareLink {
    private val UUID = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    private val ISO = Regex("^\\d{4}-\\d\\d-\\d\\dT\\d\\d:\\d\\d:\\d\\d(\\.\\d+)?Z$")
    private val RANDOM_NAME = Regex("nonce|rand|uuid|request.?id|trace|idempot|correlation", RegexOption.IGNORE_CASE)
    private val HEX = Regex("^[0-9a-f]{16,64}$")
    private val EPOCH_S = 1_600_000_000L..2_500_000_000L
    private val EPOCH_MS = 1_600_000_000_000L..2_500_000_000_000L
    private const val SHORT = 4
    private const val CONTEXT = 40
    private const val MIN_CONTEXT = 4

    fun fromResponse(name: String, a: String, b: String, earlier: List<Exchange>): JSONObject? {
        if (a.length < 2 || a == "true" || a == "false") return null
        for (pair in earlier.asReversed()) {
            val first = pair.request.data.optString("pv")
            val second = pair.other.data.optString("pv")
            val source = byPath(name, a, b, first, second) ?: byText(a, b, first, second)
            if (source != null) return source.put("k", "resp").put("i", pair.request.id).put("pk", "first")
        }
        return null
    }

    fun generated(name: String, a: String, b: String): JSONObject? {
        val x = a.toLongOrNull()
        val y = b.toLongOrNull()
        val source = JSONObject().put("k", "gen")
        return when {
            x != null && y != null && x in EPOCH_S && y in EPOCH_S -> source.put("f", "s")
            x != null && y != null && x in EPOCH_MS && y in EPOCH_MS -> source.put("f", "ms")
            UUID.matches(a) && UUID.matches(b) -> source.put("f", "uuid")
            ISO.matches(a) && ISO.matches(b) -> source.put("f", "iso").put("fr", if ('.' in a) 1 else 0)
            RANDOM_NAME.containsMatchIn(name) && HEX.matches(a) && HEX.matches(b) && a.length == b.length ->
                source.put("f", "hex").put("l", a.length)
            else -> null
        }
    }

    private fun byPath(name: String, a: String, b: String, first: String, second: String): JSONObject? {
        val after = ReplayCompareFields.leaves(ReplayCompareFields.parse(second)).associate { it.name to it.value }
        val hits = ReplayCompareFields.leaves(ReplayCompareFields.parse(first))
            .filter { it.value == a && after[it.name] == b && (a.length >= SHORT || related(name, it.name)) }
        val best = hits.firstOrNull { related(name, it.name) } ?: hits.firstOrNull() ?: return null
        return JSONObject().put("p", best.name)
    }

    private fun related(field: String, path: String): Boolean {
        val left = field.substringAfterLast('.').lowercase().filter { it.isLetterOrDigit() }
        val right = path.substringAfterLast('.').lowercase().filter { it.isLetterOrDigit() }
        return left.isNotEmpty() && right.isNotEmpty() && (left.endsWith(right) || right.endsWith(left))
    }

    private fun byText(a: String, b: String, first: String, second: String): JSONObject? {
        if (a.length < SHORT || b.length < SHORT) return null
        val x = first.indexOf(a)
        val y = second.indexOf(b)
        if (x < 0 || y < 0) return null
        val before = first.substring(0, x).commonSuffixWith(second.substring(0, y)).takeLast(CONTEXT)
        val after = first.getOrNull(x + a.length)?.toString().orEmpty()
        val same = after == second.getOrNull(y + b.length)?.toString().orEmpty()
        if (before.length < MIN_CONTEXT || after.isEmpty() || !same) return null
        val works = cut(first, before, after) == a && cut(second, before, after) == b
        return if (works) JSONObject().put("bf", before).put("af", after) else null
    }

    private fun cut(text: String, before: String, after: String): String? {
        val start = text.indexOf(before).takeIf { it >= 0 }?.plus(before.length) ?: return null
        val end = text.indexOf(after, start)
        return if (end > start) text.substring(start, end) else null
    }
}
