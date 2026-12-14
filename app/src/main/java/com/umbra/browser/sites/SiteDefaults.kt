package com.umbra.browser.sites

const val SITE_TEST_URL = "https://appassets.androidplatform.net/assets/test/mic.html"
const val SITE_CHECK_URL = "https://appassets.androidplatform.net/assets/test/self.html"

object SiteDefaults {
    private val lightBlock = BlockRules(ads = true)

    fun all(): List<Site> = listOf(
        entry("test", SITE_TEST_URL, SiteColors.Crimson, block = BlockRules()),
        entry("check", SITE_CHECK_URL, SiteColors.Steel, block = BlockRules()),
        entry("instagram", "https://www.instagram.com/direct/inbox/", SiteColors.Wine),
        entry("messenger", "https://www.messenger.com/", SiteColors.Slate, AgentKind.DESKTOP),
        entry("telegram", "https://web.telegram.org/k/", SiteColors.Steel),
        entry("whatsapp", "https://web.whatsapp.com/", SiteColors.Moss, AgentKind.DESKTOP),
        entry("discord", "https://discord.com/channels/@me", SiteColors.Plum, AgentKind.DESKTOP),
        entry("x", "https://x.com/messages", SiteColors.Ash),
        entry("snapchat", "https://www.snapchat.com/web", SiteColors.Rust, AgentKind.DESKTOP),
        entry("tiktok", "https://www.tiktok.com/messages", SiteColors.Crimson, AgentKind.DESKTOP),
        entry("reddit", "https://www.reddit.com/chat", SiteColors.Rust, AgentKind.DESKTOP),
        entry("slack", "https://app.slack.com/client", SiteColors.Plum, AgentKind.DESKTOP),
        entry("linkedin", "https://www.linkedin.com/messaging/", SiteColors.Slate, AgentKind.DESKTOP),
    )

    private fun entry(
        key: String,
        url: String,
        color: Int,
        agent: AgentKind = AgentKind.MOBILE,
        block: BlockRules = lightBlock,
    ): Site = Site(id = key, key = key, name = "", url = url, color = color, agent = agent, block = block)
}
