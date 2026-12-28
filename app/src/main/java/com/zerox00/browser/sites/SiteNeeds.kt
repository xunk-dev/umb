package com.zerox00.browser.sites

import java.net.URI
import java.net.URISyntaxException

private val DESKTOP_ONLY = setOf("web.whatsapp.com")

internal val Site.mode: AgentKind
    get() = if (agent == AgentKind.MOBILE && hostOf(url) in DESKTOP_ONLY) AgentKind.DESKTOP else agent

private fun hostOf(url: String): String? = try {
    URI(url.trim()).host?.lowercase()
} catch (e: URISyntaxException) {
    null
}
