package com.zerox00.browser.replay

import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

internal object ReplayPool {
    const val MAX_VALUES = 500
    const val MAX_VALUE = 100
    const val MAX_FILE = 200_000

    fun parse(text: String): List<String> = text.removePrefix("\uFEFF")
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && it.length <= MAX_VALUE }
        .distinct()
        .take(MAX_VALUES)
        .toList()

    fun values(data: JSONObject): List<String> {
        val list = data.optJSONArray("pl") ?: return emptyList()
        return parse((0 until list.length()).joinToString("\n") { list.optString(it) })
    }

    fun set(macro: Macro, index: Int, values: List<String>): Macro {
        val old = macro.steps.getOrNull(index) ?: return macro
        if (old.type != "input") return macro
        val data = JSONObject(old.data.toString())
        if (values.isEmpty()) data.remove("pl") else data.put("pl", JSONArray(values))
        return macro.copy(steps = macro.steps.mapIndexed { at, step -> if (at == index) ReplayStep(data) else step })
    }

    fun missing(macro: Macro): Boolean =
        macro.kind == MacroKind.UI && macro.steps.any { it.type == "input" && values(it.data).isEmpty() }

    fun next(values: List<String>, used: List<String>, random: Random): Pair<String, List<String>> {
        var seen = used.filter { it in values }
        var free = values - seen.toSet()
        if (free.isEmpty()) {
            free = if (values.size > 1) values - seen.last() else values
            seen = emptyList()
        }
        val value = free.random(random)
        return value to seen + value
    }

    fun expand(template: String, random: Random): String = TOKEN.replace(template) { match ->
        match.groupValues[1].map { if (it == '#') DIGITS.random(random) else LETTERS.random(random) }.joinToString("")
    }

    fun fill(macro: Macro, used: (String) -> List<String>, keep: (String, List<String>) -> Unit, random: Random = Random.Default): Macro {
        if (macro.kind != MacroKind.UI) return macro
        val chosen = mutableMapOf<List<String>, MutableList<String>>()
        val loop = macro.loop?.takeIf { it.optBoolean("on", true) }
        val steps = macro.steps.mapIndexed { at, step ->
            val values = values(step.data)
            if (step.type != "input" || values.isEmpty()) return@mapIndexed step
            val inLoop = loop != null && at in loop.optInt("from")..loop.optInt("to")
            val count = if (inLoop) loop?.optInt("max", 1) ?: 1 else 1
            val picks = chosen.getOrPut(values) { mutableListOf() }
            val key = values.hashCode().toString()
            while (picks.size < count) {
                val (picked, seen) = next(values, used(key), random)
                keep(key, seen)
                picks.add(expand(picked, random))
            }
            val data = JSONObject(step.data.toString()).put("v", picks.first())
            if (inLoop) data.put("pv", JSONArray(picks.take(count)))
            ReplayStep(data)
        }
        return macro.copy(steps = steps)
    }

    fun setSimilar(macro: Macro, index: Int, on: Boolean): Macro {
        val old = macro.steps.getOrNull(index) ?: return macro
        if (old.type != "click" && old.type != "tap") return macro
        val data = JSONObject(old.data.toString())
        if (on) data.put("rn", true) else data.remove("rn")
        return macro.copy(steps = macro.steps.mapIndexed { at, step -> if (at == index) ReplayStep(data) else step })
    }

    private const val DIGITS = "0123456789"
    private const val LETTERS = "abcdefghijklmnopqrstuvwxyz"
    private val TOKEN = Regex("\\{([#?]{1,20})\\}")
}
