package com.zerox00.browser.ghost

data class GhostBrand(val brand: String, val major: String, val full: String)

object GhostBrands {
    private val GREASE_CHARS = listOf(" ", "(", ":", "-", ".", "/", ")", ";", "=", "?", "_")
    private val GREASE_VERSIONS = listOf("8", "99", "24")
    private val ORDERS = listOf(
        intArrayOf(0, 1, 2),
        intArrayOf(0, 2, 1),
        intArrayOf(1, 0, 2),
        intArrayOf(1, 2, 0),
        intArrayOf(2, 0, 1),
        intArrayOf(2, 1, 0),
    )

    fun grease(major: Int): GhostBrand {
        val name = "Not${GREASE_CHARS[major % GREASE_CHARS.size]}A${GREASE_CHARS[(major + 1) % GREASE_CHARS.size]}Brand"
        val version = GREASE_VERSIONS[major % GREASE_VERSIONS.size]
        return GhostBrand(name, version, "$version.0.0.0")
    }

    fun list(major: Int, full: String = fullVersion(major)): List<GhostBrand> {
        val order = ORDERS[major % ORDERS.size]
        val slots = arrayOfNulls<GhostBrand>(order.size)
        slots[order[0]] = grease(major)
        slots[order[1]] = GhostBrand("Chromium", major.toString(), full)
        slots[order[2]] = GhostBrand("Google Chrome", major.toString(), full)
        return slots.filterNotNull()
    }

    fun fullVersion(major: Int, real: String? = null): String =
        real?.takeIf { Regex("$major(\\.\\d+){3}").matches(it) } ?: "$major.0.0.0"
}
