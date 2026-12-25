package com.zerox00.browser.ghost

import java.nio.ByteBuffer
import java.security.MessageDigest

object GhostSiteProfile {
    const val TEMPLATE = "tpl:"

    fun load(
        base: GhostProfile,
        choice: String,
        siteKey: String,
        templates: Map<String, GhostProfile> = emptyMap(),
    ): GhostProfile {
        if (!base.on) return base
        val dressed = wear(base, choice, siteKey, templates)
        return dressed.copy(seed = seedFor(dressed.seed, siteKey))
    }

    fun wear(
        base: GhostProfile,
        choice: String,
        siteKey: String,
        templates: Map<String, GhostProfile> = emptyMap(),
    ): GhostProfile = when {
        choice.isEmpty() -> base
        choice.startsWith(TEMPLATE) ->
            templates[choice.removePrefix(TEMPLATE)]?.let { GhostFix.wearing(base, it) } ?: base
        else -> GhostPresets.apply(base, choice, siteKey.hashCode())
    }

    fun known(choice: String, templates: Map<String, GhostProfile> = emptyMap()): String = choice.takeIf {
        it == GhostPresets.RANDOM || GhostPresets.find(it) != null ||
            (it.startsWith(TEMPLATE) && it.removePrefix(TEMPLATE) in templates)
    }.orEmpty()

    fun seedFor(seed: Int, siteKey: String): Int {
        val digest = MessageDigest.getInstance("SHA-256").digest("$seed|$siteKey".toByteArray(Charsets.UTF_8))
        val mixed = ByteBuffer.wrap(digest).int
        return if (mixed == 0) 1 else mixed
    }
}
