package com.zerox00.browser.sites

enum class AgentKind { MOBILE, DESKTOP, CUSTOM }

data class BlockRules(
    val images: Boolean = false,
    val video: Boolean = false,
    val feed: Boolean = false,
    val ads: Boolean = false,
    val hideCss: String = "",
)

data class Site(
    val id: String,
    val key: String,
    val name: String,
    val url: String,
    val color: Int,
    val agent: AgentKind = AgentKind.MOBILE,
    val customAgent: String = "",
    val block: BlockRules = BlockRules(),
    val pull: Boolean = true,
)
