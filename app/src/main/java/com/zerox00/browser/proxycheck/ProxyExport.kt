package com.zerox00.browser.proxycheck

import com.zerox00.browser.web.ProxyUrl

internal object ProxyExport {
    fun pick(results: List<CheckOutcome>, fastMs: Int?): List<CheckOutcome> =
        if (fastMs == null) results else results.filter { it.totalMs <= fastMs }

    fun text(list: List<CheckOutcome>): String = list.joinToString("\n", postfix = "\n") { it.entry.url() }

    fun appUrl(outcome: CheckOutcome): String? {
        val entry = outcome.entry
        val kind = entry.kind ?: return null
        if (kind == ProxyKind.SOCKS4 || kind == ProxyKind.SOCKS) return null
        if (entry.user.isNotEmpty() && kind == ProxyKind.SOCKS5) return null
        val host = if (entry.host.contains(':')) "[${entry.host}]" else entry.host
        val url = "${kind.scheme}://$host:${entry.port}"
        return if (ProxyUrl.parse(url) == null) null else url
    }
}
