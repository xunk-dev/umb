package com.zerox00.browser.editor

import com.zerox00.browser.sites.SiteList

private val SCHEMED = Regex("https?://[^\\s<>\"«»]+", RegexOption.IGNORE_CASE)
private val BARE = Regex("([A-Za-z0-9-]+\\.)+[A-Za-z]{2,}([/?#:].*)?")
private const val EDGES = ".,;:!?()[]{}<>\"'«»،؛؟"

fun pastedLink(text: String): String {
    val whole = text.trim()
    if (whole.none { it.isWhitespace() } && SiteList.normalizeUrl(whole) != null) return whole
    val schemed = SCHEMED.find(whole)?.value?.trimEnd { it in EDGES }
    val found = schemed ?: whole.split(Regex("\\s+"))
        .map { word -> word.trim { it in EDGES } }
        .firstOrNull { BARE.matches(it) }
    return found ?: whole
}
