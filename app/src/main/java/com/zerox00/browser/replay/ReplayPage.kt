package com.zerox00.browser.replay

internal interface ReplayPage {
    fun send(json: String)
    fun load(url: String)
    fun url(): String
    fun tap(x: Float, y: Float, vw: Double)
}

internal interface ReplayEvents {
    fun changed(ui: ReplayUi)
    fun recorded(draft: Macro)
    fun arm(ms: Long, token: Int)
}
