package com.umbra.browser.editor

import com.umbra.browser.sites.AgentKind
import com.umbra.browser.sites.BlockRules
import com.umbra.browser.sites.PageName
import com.umbra.browser.sites.Site
import com.umbra.browser.sites.SiteColors
import com.umbra.browser.sites.SiteList

enum class DraftError { NAME, URL, AGENT }

data class SiteDraft(
    val id: String,
    val key: String,
    val name: String,
    val url: String,
    val color: Int,
    val agent: AgentKind,
    val customAgent: String,
    val block: BlockRules,
    val isNew: Boolean,
    val autoName: Boolean = true,
    val filled: Boolean = false,
    val originalUrl: String = "",
) {
    fun wantsName(): Boolean {
        val next = SiteList.normalizeUrl(url) ?: return false
        return autoName && (isNew || PageName.bareHost(next) != PageName.bareHost(originalUrl))
    }

    fun typedName(text: String): SiteDraft = copy(name = text, autoName = text.isBlank(), filled = false)

    fun fetchedName(text: String): SiteDraft =
        if (wantsName() && text.isNotBlank()) copy(name = text, filled = true) else this

    fun error(): DraftError? = when {
        name.isBlank() -> DraftError.NAME
        SiteList.normalizeUrl(url) == null -> DraftError.URL
        agent == AgentKind.CUSTOM && customAgent.isBlank() -> DraftError.AGENT
        else -> null
    }

    fun toSite(defaultLabel: String): Site {
        val trimmed = name.trim()
        val stored = if (key.isNotEmpty() && trimmed == defaultLabel) "" else trimmed
        return Site(
            id = id,
            key = key,
            name = stored,
            url = SiteList.normalizeUrl(url).orEmpty(),
            color = color,
            agent = agent,
            customAgent = customAgent.trim(),
            block = block.copy(hideCss = block.hideCss.trim()),
        )
    }

    companion object {
        fun from(site: Site?, freshId: String, label: String): SiteDraft {
            if (site == null) return blank(freshId)
            return SiteDraft(
                id = site.id,
                key = site.key,
                name = label,
                url = site.url,
                color = site.color,
                agent = site.agent,
                customAgent = site.customAgent,
                block = site.block,
                isNew = false,
                originalUrl = site.url,
            )
        }

        private fun blank(freshId: String) = SiteDraft(
            id = freshId,
            key = "",
            name = "",
            url = "",
            color = SiteColors.Crimson,
            agent = AgentKind.MOBILE,
            customAgent = "",
            block = BlockRules(ads = true),
            isNew = true,
        )
    }
}
