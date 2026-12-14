package com.umbra.browser.sites

internal object SiteFixes {
    const val VERSION = 2

    private val oldBlock = BlockRules(video = true, feed = true, ads = true)
    private val desktopKeys = setOf("messenger", "discord", "tiktok", "reddit", "linkedin")

    fun apply(list: List<Site>, from: Int = 0): List<Site> = list.map { fix(it, from) }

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
