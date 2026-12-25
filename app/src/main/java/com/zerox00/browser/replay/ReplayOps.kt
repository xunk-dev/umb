package com.zerox00.browser.replay

import com.zerox00.browser.web.SiteFamily
import org.json.JSONObject
import java.net.URI
import java.net.URISyntaxException

internal object ReplayOps {
    const val MAX_STEPS = 1000
    const val MAX_NET = 200
    const val MAX_DELAY = 120_000
    const val MAX_NAME = 60
    const val MAX_REQ = 300
    const val MAX_BODY = 65536
    const val MAX_REQ_BYTES = 1_500_000
    const val DEFAULT_GAP = 300
    val TYPES = setOf("click", "tap", "input", "change", "select", "scroll", "key", "nav", "manual")

    fun deleteStep(macro: Macro, index: Int): Macro {
        if (index !in macro.steps.indices) return macro
        return macro.copy(steps = macro.steps.filterIndexed { at, _ -> at != index })
    }

    fun setDelay(macro: Macro, index: Int, ms: Int): Macro {
        val old = macro.steps.getOrNull(index) ?: return macro
        val data = JSONObject(old.data.toString()).put("d", ms.coerceIn(0, MAX_DELAY))
        return macro.copy(steps = macro.steps.mapIndexed { at, step -> if (at == index) ReplayStep(data) else step })
    }

    fun rename(macro: Macro, name: String): Macro = macro.copy(name = name.trim().take(MAX_NAME).ifEmpty { macro.name })

    fun isWeb(url: String): Boolean = url.startsWith("https://") || url.startsWith("http://")

    fun navHosts(steps: List<ReplayStep>): Set<String> = steps
        .filter { it.type == "nav" }
        .map { SiteFamily.hostOf(it.data.optString("url")) }
        .filter { it.isNotEmpty() }
        .toSet()

    fun foreignHosts(macro: Macro, bases: Set<String>): Set<String> {
        val seen = macro.hosts + navHosts(macro.steps) + SiteFamily.hostOf(macro.startUrl)
        return seen.filter { it.isNotEmpty() && !SiteFamily.allows(bases, it) }.toSet()
    }

    fun sameDoc(a: String, b: String): Boolean = docKey(a) == docKey(b)

    fun summary(step: ReplayStep): String {
        val sel = step.data.optJSONObject("sel")
        val target = when {
            step.type == "nav" -> step.data.optString("url").removePrefix("https://").removePrefix("http://")
            sel == null -> "page"
            sel.has("id") -> "#" + sel.optString("id")
            sel.has("tx") -> sel.optString("tx")
            else -> sel.optString("tag")
        }
        val value = step.data.optString("v").takeIf { it.isNotEmpty() && step.type in setOf("input", "select", "change") }
        return listOfNotNull(step.type, target.take(32), value?.take(16)?.let { "= $it" }).joinToString(" ")
    }

    private fun docKey(url: String): String = try {
        val uri = URI(url)
        uri.host.orEmpty().lowercase() + uri.path.orEmpty().trimEnd('/')
    } catch (e: URISyntaxException) {
        url
    }
}
