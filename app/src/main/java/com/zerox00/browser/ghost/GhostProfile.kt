package com.zerox00.browser.ghost

import com.zerox00.browser.web.AdapterScript

data class GhostProfile(
    val on: Boolean = false,
    val name: String = "",
    val platform: String = "",
    val agent: String = "",
    val cores: Int = 0,
    val memory: Double = 0.0,
    val width: Int = 0,
    val height: Int = 0,
    val lang: String = "",
    val rtc: Boolean = false,
    val rtcBlock: Boolean = false,
    val noise: Boolean = false,
    val seed: Int = 0,
    val zone: String = "",
    val geo: Boolean = false,
    val hideTouch: Boolean = false,
    val preset: String = "",
    val ratio: Double = 0.0,
    val depth: Int = 0,
    val spot: String = "",
    val gpu: String = "",
) {
    fun clean(): GhostProfile = copy(
        name = name.filter { it >= ' ' && it != '\u007f' }.trim().take(MAX_NAME),
        platform = platform.takeIf { it in PLATFORMS }.orEmpty(),
        agent = agent.filter { it >= ' ' && it != '\u007f' }.trim().take(MAX_AGENT),
        cores = cores.takeIf { it in 1..32 } ?: 0,
        memory = memory.takeIf { it in MEMORY } ?: 0.0,
        width = width.takeIf { it in SCREEN } ?: 0,
        height = height.takeIf { it in SCREEN } ?: 0,
        lang = lang.trim().takeIf { LANG.matches(it) }.orEmpty(),
        zone = zone.trim().takeIf { it in ZONES }.orEmpty(),
        ratio = ratio.takeIf { it in 1.0..4.0 } ?: 0.0,
        depth = depth.takeIf { it in 16..48 } ?: 0,
        gpu = gpu.trim().takeIf { GPU.matches(it) }.orEmpty(),
        hideTouch = hideTouch && (platform !in PLATFORMS || GhostPresets.isDesktop(platform)),
    )

    fun effective(): GhostProfile {
        val p = clean()
        if (p.agent.isNotEmpty() && !GhostHints.chromium(p.agent)) return p
        val platform = p.platform.ifEmpty { platformOfFamily(agentFamilyOf(p.agent)) }
        if (platform.isEmpty()) return p
        val fits = familyOf(platform) == agentFamilyOf(p.agent)
        val agent = if (fits) p.agent else GhostPresets.agentFor(platform) ?: GhostHints.PHONE_AGENT
        return p.copy(platform = platform, agent = agent)
    }

    fun script(proxied: Boolean = false): String {
        if (!on) return if (proxied) PROXY_ONLY else ""
        val p = effective()
        val parts = ArrayList<String>()
        if (p.name.isNotEmpty()) parts += "name:${AdapterScript.quote(p.name)}"
        if (p.platform.isNotEmpty()) parts += "platform:${AdapterScript.quote(p.platform)}"
        if (p.cores > 0) parts += "cores:${p.cores}"
        if (p.memory > 0.0) parts += "memory:${p.memory}"
        if (p.width > 0 && p.height > 0) parts += "width:${p.width},height:${p.height}"
        if (p.lang.isNotEmpty()) parts += "lang:${AdapterScript.quote(p.lang)}"
        if (p.zone.isNotEmpty()) parts += "zone:${AdapterScript.quote(p.zone)}"
        if (p.geo) parts += "geo:true"
        GhostSpot.parse(p.spot)?.let { if (!p.geo) parts += "spot:[${it.first},${it.second}]" }
        if (p.ratio > 0.0) parts += "ratio:${p.ratio}"
        if (p.depth > 0) parts += "depth:${p.depth}"
        if (p.gpu.isNotEmpty() && GhostPresets.isDesktop(p.platform)) parts += "gpu:${AdapterScript.quote(p.gpu)}"
        if (p.hideTouch) parts += "hideTouch:true"
        if (p.rtc && !p.rtcBlock) parts += "rtc:true"
        if (p.rtcBlock) parts += "rtcBlock:true" else if (proxied) parts += "rtcRelay:true"
        if (p.noise) parts += "noise:true,seed:${p.seed}"
        GhostHints.of(p.platform)?.let { parts += "hints:${it.script()}" }
        if (parts.isEmpty()) return ""
        parts += "mark:true"
        return "self.__mxGhost={${parts.joinToString(",")}};\n"
    }

    fun acceptLanguage(): String? {
        if (!on) return null
        val lang = clean().lang.ifEmpty { return null }
        val base = lang.substringBefore('-')
        return if (base == lang) lang else "$lang,$base;q=0.9"
    }

    fun conflicts(): List<GhostConflict> {
        val out = ArrayList<GhostConflict>()
        val p = clean()
        val family = familyOf(p.platform)
        val agentFamily = agentFamilyOf(p.agent)
        if (family != null && agentFamily != null && family != agentFamily) out += GhostConflict.AGENT_SYSTEM
        val desktop = GhostPresets.isDesktop(p.platform)
        if (p.platform.isNotEmpty() && !desktop && p.width > 900) out += GhostConflict.PHONE_SCREEN
        if (desktop && p.width in 1..799) out += GhostConflict.DESKTOP_SCREEN
        if ((family == "mac" && p.cores > 24) || (family == "android" && p.cores > 8)) out += GhostConflict.CORES
        if ((family == "mac" && p.memory > 0.0 && p.memory < 8.0) || (desktop && p.memory in 0.1..1.9)) out += GhostConflict.MEMORY
        val gpuFamily = gpuFamilyOf(p.gpu)
        if (family != null && gpuFamily != null && family != gpuFamily) out += GhostConflict.GPU_SYSTEM
        if (desktop) out += listOf(GhostConflict.FONTS, GhostConflict.GPU)
        if (p.lang.startsWith("ar") && FAR_ZONES.any { p.zone.startsWith(it) }) out += GhostConflict.LANG_ZONE
        return out
    }

    fun agentOverride(major: Int = GhostHints.FALLBACK_MAJOR): String? =
        if (on) effective().agent.replace(GhostHints.PLACEHOLDER, "$major.0.0.0").ifEmpty { null } else null

    fun hints(): GhostHints? = if (on) GhostHints.of(effective().platform) else null

    companion object {
        const val MAX_NAME = 40
        private const val PROXY_ONLY = "self.__mxGhost={rtcRelay:true,only:'rtc'};\n"
        const val MAX_AGENT = 300
        val PLATFORMS = listOf("Win32", "MacIntel", "Linux x86_64", "Linux armv81")
        val MEMORY = listOf(0.25, 0.5, 1.0, 2.0, 4.0, 8.0)
        private val FAR_ZONES = listOf("America/", "Europe/", "Asia/Tokyo", "Asia/Shanghai", "Asia/Seoul", "Australia/", "Pacific/")
        val SCREEN = 320..7680
        const val MAX_GPU = 200
        val GPU = Regex("ANGLE \\([^,()\\u0000-\\u001f]{1,40}, [^\\u0000-\\u001f]{1,${MAX_GPU - 50}}\\)")
        private val ZONES: Set<String> by lazy { java.util.TimeZone.getAvailableIDs().toSet() }
        private val LANG = Regex("[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})?")
    }
}

enum class GhostConflict {
    AGENT_SYSTEM, PHONE_SCREEN, DESKTOP_SCREEN, CORES, MEMORY, LANG_ZONE, FONTS, GPU, GPU_SYSTEM;

    companion object {
        val UNFIXABLE = setOf(FONTS, GPU)
    }
}

internal fun familyOf(platform: String): String? = when {
    platform == "Win32" -> "windows"
    platform == "MacIntel" -> "mac"
    platform.startsWith("Linux arm") -> "android"
    platform.startsWith("Linux") -> "linux"
    else -> null
}

internal fun agentFamilyOf(agent: String): String? = when {
    agent.isBlank() -> null
    agent.contains("Android", true) -> "android"
    agent.contains("Windows", true) -> "windows"
    agent.contains("Macintosh", true) || agent.contains("Mac OS X", true) -> "mac"
    agent.contains("Linux", true) || agent.contains("X11", true) -> "linux"
    else -> null
}

private fun platformOfFamily(family: String?): String = when (family) {
    "windows" -> "Win32"
    "mac" -> "MacIntel"
    "linux" -> "Linux x86_64"
    "android" -> "Linux armv81"
    else -> ""
}

private fun gpuFamilyOf(gpu: String): String? = when {
    gpu.isEmpty() -> null
    gpu.contains("Metal Renderer") -> "mac"
    gpu.contains("Direct3D") -> "windows"
    gpu.contains("OpenGL") -> "linux"
    else -> null
}
