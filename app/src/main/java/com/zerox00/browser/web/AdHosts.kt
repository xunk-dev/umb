package com.zerox00.browser.web

internal object AdHosts {
    private val domains = listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "googletagservices.com",
        "googletagmanager.com",
        "google-analytics.com",
        "adservice.google.com",
        "adnxs.com",
        "adsrvr.org",
        "amazon-adsystem.com",
        "criteo.com",
        "criteo.net",
        "moatads.com",
        "openx.net",
        "outbrain.com",
        "pubmatic.com",
        "rubiconproject.com",
        "scorecardresearch.com",
        "taboola.com",
        "hotjar.com",
        "quantserve.com",
        "ads.twitter.com",
        "analytics.twitter.com",
        "ads-api.twitter.com",
    )

    fun matches(host: String): Boolean {
        val lower = host.lowercase()
        return domains.any { lower == it || lower.endsWith(".$it") }
    }
}
