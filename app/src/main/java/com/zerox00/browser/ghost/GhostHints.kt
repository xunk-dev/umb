package com.zerox00.browser.ghost

data class GhostHints(
    val platform: String,
    val platformVersion: String,
    val architecture: String,
    val bitness: Int,
    val model: String,
    val mobile: Boolean,
) {
    fun script(): String {
        val bits = if (bitness > 0) bitness.toString() else ""
        return "{platformVersion:\"$platformVersion\",architecture:\"$architecture\",bitness:\"$bits\",model:\"$model\"}"
    }

    companion object {
        const val PLACEHOLDER = "{CHROME}"
        const val FALLBACK_MAJOR = 130
        const val PHONE_AGENT =
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$PLACEHOLDER Mobile Safari/537.36"
        private const val PHONE_PLATFORM = "Linux armv81"

        fun phoneAgent(major: Int): String = PHONE_AGENT.replace(PLACEHOLDER, "$major.0.0.0")

        fun forAgent(agent: String): GhostHints = of(platformOf(agent)) ?: of(PHONE_PLATFORM)!!

        fun chromium(agent: String): Boolean = agent.contains("Chrome/")

        fun majorOf(agent: String): Int? = Regex("Chrome/(\\d{2,3})\\.").find(agent)?.groupValues?.get(1)?.toIntOrNull()

        private fun platformOf(agent: String): String = when {
            agent.contains("iPhone") || agent.contains("iPad") -> PHONE_PLATFORM
            agent.contains("Android", true) -> PHONE_PLATFORM
            agent.contains("Windows", true) -> "Win32"
            agent.contains("Macintosh", true) || agent.contains("Mac OS X", true) -> "MacIntel"
            agent.contains("X11", true) || agent.contains("Linux", true) -> "Linux x86_64"
            else -> PHONE_PLATFORM
        }

        fun of(platform: String): GhostHints? = when {
            platform == "Win32" -> GhostHints("Windows", "10.0.0", "x86", 64, "", false)
            platform == "MacIntel" -> GhostHints("macOS", "13.6.0", "arm", 64, "", false)
            platform.startsWith("Linux armv") || platform.startsWith("Linux aarch") -> GhostHints("Android", "10.0.0", "", 0, "K", true)
            platform.startsWith("Linux") -> GhostHints("Linux", "6.5.0", "x86", 64, "", false)
            else -> null
        }
    }
}
