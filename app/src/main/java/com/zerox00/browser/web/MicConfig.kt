package com.zerox00.browser.web

data class MicConfig(
    val leadMs: Int = 300,
    val tailMs: Int = 250,
    val autoStop: Boolean = false,
    val auto: Boolean = false,
    val gain: Double = 1.0,
    val fromMs: Long = 0,
    val toMs: Long = 0,
) {
    fun prefix(): String =
        "window.__mxConfig={lead:${leadMs / 1000.0},tail:${tailMs / 1000.0},autoStop:$autoStop,auto:$auto,gain:$gain,from:${fromMs / 1000.0},to:${toMs / 1000.0}};\n"
}
