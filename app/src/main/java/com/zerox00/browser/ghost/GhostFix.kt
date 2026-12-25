package com.zerox00.browser.ghost

object GhostFix {
    const val CHECKS = 6

    fun open(profile: GhostProfile): List<GhostConflict> = profile.conflicts().filterNot { it in GhostConflict.UNFIXABLE }

    fun score(profile: GhostProfile): Int = (CHECKS - open(profile).size).coerceIn(0, CHECKS)

    fun fix(profile: GhostProfile): GhostProfile = open(profile).fold(profile) { p, conflict -> solve(p, conflict) }

    private fun solve(p: GhostProfile, conflict: GhostConflict): GhostProfile = when (conflict) {
        GhostConflict.AGENT_SYSTEM ->
            p.copy(agent = GhostPresets.agentFor(p.platform) ?: GhostHints.PHONE_AGENT, preset = "")
        GhostConflict.PHONE_SCREEN -> p.copy(width = 412, height = 915, ratio = 2.625, preset = "")
        GhostConflict.DESKTOP_SCREEN -> p.copy(width = 1920, height = 1080, ratio = 1.0, preset = "")
        GhostConflict.CORES -> p.copy(cores = if (p.platform == "MacIntel") 10 else 8, preset = "")
        GhostConflict.MEMORY -> p.copy(memory = 8.0, preset = "")
        GhostConflict.GPU_SYSTEM -> p.copy(gpu = "", preset = "")
        GhostConflict.LANG_ZONE -> p.copy(zone = "")
        GhostConflict.FONTS, GhostConflict.GPU -> p
    }

    fun restored(profile: GhostProfile): GhostProfile = wearing(profile, GhostProfile())

    fun wearing(current: GhostProfile, saved: GhostProfile): GhostProfile = current.copy(
        name = saved.name,
        platform = saved.platform,
        agent = saved.agent,
        cores = saved.cores,
        memory = saved.memory,
        width = saved.width,
        height = saved.height,
        ratio = saved.ratio,
        depth = saved.depth,
        gpu = saved.gpu,
        hideTouch = saved.hideTouch,
        preset = saved.preset,
    )
}
