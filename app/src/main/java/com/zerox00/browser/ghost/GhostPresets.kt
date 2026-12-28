package com.zerox00.browser.ghost

data class GhostScreen(val width: Int, val height: Int, val ratio: Double)

data class GhostPreset(
    val id: String,
    val platform: String,
    val agent: String,
    val cores: List<Int>,
    val memory: List<Double>,
    val screens: List<GhostScreen>,
    val depth: Int = 24,
    val gpu: String = "",
)

object GhostPresets {
    const val RANDOM = "random"
    private const val CHROME = "Chrome/${GhostHints.PLACEHOLDER}"
    private const val WIN = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) $CHROME Safari/537.36"
    private const val MAC = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) $CHROME Safari/537.36"
    private const val LINUX = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) $CHROME Safari/537.36"
    private const val PHONE = GhostHints.PHONE_AGENT

    val all = listOf(
        GhostPreset(
            "win_laptop", "Win32", WIN, listOf(4, 8, 12), listOf(4.0, 8.0),
            listOf(GhostScreen(1536, 864, 1.25), GhostScreen(1366, 768, 1.0), GhostScreen(1920, 1080, 1.0)),
        ),
        GhostPreset(
            "win_desktop", "Win32", WIN, listOf(8, 12, 16), listOf(8.0),
            listOf(GhostScreen(1920, 1080, 1.0), GhostScreen(2560, 1440, 1.0)),
        ),
        GhostPreset(
            "mac", "MacIntel", MAC, listOf(8, 10), listOf(8.0),
            listOf(GhostScreen(1440, 900, 2.0), GhostScreen(1512, 982, 2.0), GhostScreen(1728, 1117, 2.0)),
        ),
        GhostPreset(
            "linux", "Linux x86_64", LINUX, listOf(4, 8, 16), listOf(8.0),
            listOf(GhostScreen(1920, 1080, 1.0), GhostScreen(1366, 768, 1.0)),
        ),
        GhostPreset(
            "android", "Linux armv81", PHONE, emptyList(), emptyList(),
            listOf(GhostScreen(360, 800, 3.0), GhostScreen(393, 873, 2.75), GhostScreen(412, 915, 2.625)), depth = 0,
        ),
    )

    fun find(id: String): GhostPreset? = all.firstOrNull { it.id == id } ?: GhostDevices.find(id)?.preset

    fun agentFor(platform: String): String? = when (platform) {
        "Win32" -> WIN
        "MacIntel" -> MAC
        "Linux x86_64" -> LINUX
        else -> null
    }

    fun retarget(profile: GhostProfile, platform: String): GhostProfile {
        val desktop = isDesktop(platform)
        val fitting = platform.isNotEmpty() && familyOf(platform) == agentFamilyOf(profile.agent)
        val agent = when {
            platform.isEmpty() -> ""
            fitting -> profile.agent
            desktop -> agentFor(platform).orEmpty()
            else -> PHONE
        }
        return profile.copy(
            platform = platform,
            agent = agent,
            preset = "",
            gpu = if (desktop) profile.gpu else "",
            hideTouch = desktop && profile.hideTouch,
        )
    }

    fun isDesktop(platform: String): Boolean = platform == "Win32" || platform == "MacIntel" || platform.startsWith("Linux x86")

    private val coherent: List<GhostPreset> by lazy { all.filter { !isDesktop(it.platform) } }

    fun apply(profile: GhostProfile, id: String, salt: Int = 0): GhostProfile {
        val preset = if (id == RANDOM) coherent[roll(profile.seed, salt, coherent.size, 0)] else find(id) ?: return profile
        val screen = pick(preset.screens, profile.seed, salt, 1)
        return profile.copy(
            preset = id,
            platform = preset.platform,
            agent = preset.agent,
            cores = pick(preset.cores, profile.seed, salt, 2) ?: 0,
            memory = pick(preset.memory, profile.seed, salt, 3) ?: 0.0,
            width = screen?.width ?: 0,
            height = screen?.height ?: 0,
            ratio = screen?.ratio ?: 0.0,
            depth = preset.depth,
            gpu = preset.gpu,
            hideTouch = isDesktop(preset.platform) && profile.hideTouch,
        )
    }

    private fun <T> pick(list: List<T>, seed: Int, salt: Int, slot: Int): T? =
        if (list.isEmpty()) null else list[roll(seed, salt, list.size, slot)]

    private fun roll(seed: Int, salt: Int, size: Int, slot: Int): Int {
        val mixed = ((seed xor salt) * 31 + slot + 1) * -1640531527
        return (mixed xor (mixed ushr 15)).let { (it and Int.MAX_VALUE) % size }
    }
}
