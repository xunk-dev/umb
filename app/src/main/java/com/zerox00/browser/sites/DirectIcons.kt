package com.zerox00.browser.sites

internal object DirectIcons {
    private val links = mapOf(
        "instagram" to listOf(
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/a/a5/Instagram_icon.png/500px-Instagram_icon.png",
        ),
        "linkedin" to listOf(
            "https://commons.wikimedia.org/wiki/Special:FilePath/LinkedIn_icon.svg?width=500",
        ),
    )

    fun of(site: Site): List<String> = links[site.key].orEmpty()
}
