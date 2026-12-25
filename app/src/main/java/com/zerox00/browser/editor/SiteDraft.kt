package com.zerox00.browser.editor

import com.zerox00.browser.sites.AgentKind
import com.zerox00.browser.sites.BlockRules
import com.zerox00.browser.sites.PageName
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.SiteColors
import com.zerox00.browser.sites.SiteDefaults
import com.zerox00.browser.sites.SiteList
import com.zerox00.browser.web.SiteFamily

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
    val pull: Boolean = true,
) {
    fun wantsName(): Boolean {
        val next = SiteList.normalizeUrl(url) ?: return false
        return autoName && (isNew || PageName.bareHost(next) != PageName.bareHost(originalUrl))
    }

    fun typedName(text: String): SiteDraft = copy(name = text, autoName = text.isBlank(), filled = false)

    fun fetchedName(text: String): SiteDraft =
        if (wantsName() && text.isNotBlank()) copy(name = text, filled = true) else this

    fun error(): DraftError? = when {
        SiteList.normalizeUrl(url) == null -> DraftError.URL
        name.isBlank() -> DraftError.NAME
        agent == AgentKind.CUSTOM && customAgent.isBlank() -> DraftError.AGENT
        else -> null
    }

    fun toSite(defaultLabel: String): Site {
        val trimmed = name.trim()
        val owner = keyFor(SiteList.normalizeUrl(url).orEmpty())
        val builtInName = owner == key && SiteDefaults.all().any { it.id == key }
        val stored = if (builtInName && trimmed == defaultLabel) "" else trimmed
        return Site(
            id = id,
            key = owner,
            name = stored,
            url = SiteList.normalizeUrl(url).orEmpty(),
            color = color,
            agent = agent,
            customAgent = customAgent.trim(),
            block = block.copy(hideCss = block.hideCss.trim()),
            pull = pull,
        )
    }

    private fun keyFor(next: String): String {
        val builtIn = SiteDefaults.all().firstOrNull { it.id == id } ?: return key.ifEmpty { id }
        val family = SiteFamily.bases(SiteFamily.hostOf(builtIn.url), builtIn.key)
        return if (SiteFamily.allows(family, SiteFamily.hostOf(next))) builtIn.key else "moved_$id"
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
                pull = site.pull,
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
