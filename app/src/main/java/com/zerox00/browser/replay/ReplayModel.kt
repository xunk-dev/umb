package com.zerox00.browser.replay

import org.json.JSONObject

data class ReplayStep(val data: JSONObject) {
    val type: String get() = data.optString("t")
    val delay: Int get() = data.optInt("d")
}

data class NetEntry(val method: String, val url: String, val status: Int, val ms: Int)

enum class MacroKind { UI, REQUESTS }

enum class ReqState { READY, LIVE, NATIVE, MANUAL, CANT }

enum class BindState { BOUND, GENERATED, FORMULA, MANUAL }

data class ReplayReq(val data: JSONObject) {
    val id: Int get() = data.optInt("id")
    val method: String get() = data.optString("m")
    val url: String get() = data.optString("u")
    val enabled: Boolean get() = data.optBoolean("on", true)
    val status: Int get() = data.optInt("s")
}

data class ReqStatus(val state: ReqState, val why: String = "")

data class BindingView(val where: String, val name: String, val source: String, val state: BindState)

data class ReqPlan(
    val macro: Macro,
    val first: List<String>,
    val changing: Int,
    val foreign: List<String>,
    val counts: Map<ReqState, Int>,
    val total: Int,
    val iterations: Int = 0,
    val estimated: Int = 0,
    val gap: Int = 0,
)

data class Macro(
    val id: String,
    val host: String,
    val name: String,
    val startUrl: String,
    val steps: List<ReplayStep>,
    val net: List<NetEntry> = emptyList(),
    val hosts: Set<String> = emptySet(),
    val trusted: Boolean = false,
    val created: Long = 0L,
    val kind: MacroKind = MacroKind.UI,
    val reqs: List<ReplayReq> = emptyList(),
    val reqCount: Int = reqs.size,
    val skipped: Set<String> = emptySet(),
    val minGap: Int = ReplayOps.DEFAULT_GAP,
    val loop: JSONObject? = null,
    val ws: Boolean = false,
)

enum class ReplayMode { IDLE, RECORDING, PLAYING, PAUSED, FAILED, DONE }

data class ReplayUi(
    val mode: ReplayMode = ReplayMode.IDLE,
    val index: Int = 0,
    val total: Int = 0,
    val recorded: Int = 0,
    val failIndex: Int = -1,
    val failWhy: String = "",
    val manual: Boolean = false,
    val kind: MacroKind = MacroKind.UI,
    val status: Int = 0,
    val failStatus: Int = 0,
    val field: String = "",
    val recordedReqs: Int = 0,
    val iter: Int = 0,
    val iterMax: Int = 0,
    val report: String = "",
)

data class ImportResult(val added: Int, val skipped: Int)
