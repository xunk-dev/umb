package com.zerox00.browser.sites

internal object SiteFixes {
    const val VERSION = 4

    private const val RETIRED_PAGE = "/assets/test/mic.html"

    private val oldBlock = BlockRules(video = true, feed = true, ads = true)
    private val desktopKeys = setOf("messenger", "discord", "tiktok", "reddit", "linkedin")

    fun apply(list: List<Site>, from: Int = 0): List<Site> =
        list.map { moveMessenger(if (from >= 2) it else fix(it, from)) }

    private val oldMessenger = setOf("https://www.messenger.com/", "https://www.facebook.com/messages/")

    private fun moveMessenger(site: Site): Site =
        if (site.key == "messenger" && site.url in oldMessenger) {
            site.copy(url = "https://www.facebook.com/", agent = AgentKind.MOBILE)
        } else {
            site
        }

    fun builtIns(list: List<Site>): List<Site> {
        val kept = list.filterNot { it.url.endsWith(RETIRED_PAGE) }
        return SiteList.withMissing(owned(kept), SiteDefaults.all().filter { it.id == SiteDefaults.CHECK })
    }

    private fun owned(list: List<Site>): List<Site> =
        list.map { if (it.key.isEmpty()) it.copy(key = it.id) else it }

    private fun fix(site: Site, from: Int): Site {
        val builtIn = site.id == site.key && SiteDefaults.all().any { it.id == site.id }
        if (!builtIn) return site
        if (from >= 1) return showFeed(site)
        val block = if (site.block == oldBlock) BlockRules(feed = true, ads = true) else site.block
        val plain = site.agent == AgentKind.MOBILE && site.customAgent.isBlank()
        val agent = if (plain && site.key in desktopKeys) AgentKind.DESKTOP else site.agent
        return showFeed(site.copy(block = block, agent = agent))
    }

    private fun showFeed(site: Site): Site = site.copy(block = site.block.copy(feed = false))
}
