package com.zerox00.browser.web

import com.zerox00.browser.sites.BlockRules
import com.zerox00.browser.sites.Site

internal object PageCss {
    private val feedSelectors = mapOf(
        "x" to listOf("[data-testid=\"sidebarColumn\"]", "a[href=\"/home\"]", "a[href=\"/explore\"]"),
    )

    private const val STYLE_JS = "(function(){var s=document.createElement('style');s.id='mx-block';" +
        "s.textContent=__CSS__;" +
        "function put(){var r=document.head||document.documentElement;if(r&&!s.isConnected)r.appendChild(s);}" +
        "var mo=new MutationObserver(function(){put();watch();});" +
        "function watch(){if(document.documentElement)mo.observe(document.documentElement,{childList:true});}" +
        "put();watch();mo.observe(document,{childList:true});" +
        "document.addEventListener('DOMContentLoaded',put);})();"

    fun selectors(rules: BlockRules, key: String): List<String> {
        val list = mutableListOf<String>()
        if (rules.feed) list += feedSelectors[key].orEmpty()
        list += splitCustom(rules.hideCss)
        return list.distinct()
    }

    fun css(rules: BlockRules, key: String): String =
        selectors(rules, key).joinToString("") { "$it{display:none!important}" }

    fun script(site: Site): String {
        val css = css(site.block, site.key)
        return if (css.isEmpty()) "" else STYLE_JS.replace("__CSS__", jsString(css))
    }

    fun splitCustom(text: String): List<String> {
        val parts = if (text.contains('(')) listOf(text) else text.split(',')
        return parts.map { it.trim() }.filter { usable(it) }
    }

    fun jsString(text: String): String {
        val out = StringBuilder("\"")
        for (c in text) {
            when {
                c == '\\' -> out.append("\\\\")
                c == '"' -> out.append("\\\"")
                c == '\n' -> out.append("\\n")
                c == '\r' -> out.append("\\r")
                c == '<' || c == ' ' || c == ' ' || c < ' ' -> out.append("\\u%04x".format(java.util.Locale.ROOT, c.code))
                else -> out.append(c)
            }
        }
        return out.append('"').toString()
    }

    private fun usable(selector: String): Boolean =
        selector.isNotEmpty() && !selector.startsWith("@") && !selector.contains("/*") && !selector.contains("*/")
}
