package com.zerox00.browser.replay

import com.zerox00.browser.web.AdHosts
import com.zerox00.browser.web.SiteFamily
import org.json.JSONArray
import org.json.JSONObject

internal class ReplayRecording(
    val startUrl: String = "",
    val kind: MacroKind = MacroKind.UI,
    bases: Set<String>? = null,
    val ws: Boolean = false,
) {
    val steps = mutableListOf<ReplayStep>()
    val net = mutableListOf<NetEntry>()
    val reqs = mutableListOf<ReplayReq>()
    val hosts = mutableSetOf<String>()
    val skipped = mutableSetOf<String>()
    var stopping = false
    private val guard = ReqGuard(bases, startUrl)
    private var stops = 0
    private var frames = 0
    private var lastUrl = startUrl
    private var lastStepAt: Long? = null

    init {
        SiteFamily.hostOf(startUrl).takeIf { it.isNotEmpty() }?.let { hosts += it }
    }

    fun addStep(raw: JSONObject?, now: Long) {
        if (raw == null || steps.size >= ReplayOps.MAX_STEPS) return
        val step = ReplayJson.cleanStep(raw) ?: return
        steps += step
        lastStepAt = now
    }

    fun addNet(raw: JSONObject?) {
        if (raw == null || net.size >= ReplayOps.MAX_NET) return
        net += NetEntry(raw.optString("m").take(10), raw.optString("u").take(200), raw.optInt("s"), raw.optInt("ms"))
    }

    fun addReq(raw: JSONObject?) {
        if (raw == null || kind != MacroKind.REQUESTS) return
        val skip = raw.optString("skip")
        val host = SiteFamily.hostOf(raw.optString("u"))
        if (skip.isNotEmpty()) {
            if (host.isNotEmpty() && skipped.size < MAX_SKIPPED) skipped += host
            return
        }
        if (reqs.size >= ReplayOps.MAX_REQ) return
        val req = ReplayReqJson.record(raw, reqs.size, guard)
        reqs += if (AdHosts.matches(host)) adOff(req, host) else req
    }

    fun addFrame(raw: JSONObject?) {
        if (raw == null || !ws || kind != MacroKind.REQUESTS || frames >= ReplayDyn.MAX_FRAMES || reqs.size >= ReplayOps.MAX_REQ) return
        if (!ReplayDyn.isSocket(raw.optString("u")) || !guard.allows(raw.optString("u"))) return
        frames++
        reqs += ReplayReqJson.record(raw.put("ws", 1), reqs.size, guard)
    }

    fun recCommand(): JSONObject =
        JSONObject().put("cmd", "recReq").put("count", reqs.size).put("ws", ws).put("frames", frames)
            .put("bases", JSONArray(guard.bases.orEmpty().toList()))

    fun stopped(): Boolean {
        stops++
        val need = if (kind == MacroKind.REQUESTS) 2 else 1
        return stops >= need
    }

    fun hello(url: String, now: Long) {
        SiteFamily.hostOf(url).takeIf { it.isNotEmpty() }?.let { hosts += it }
        val last = lastStepAt
        val gap = if (last == null) 0L else now - last
        val quiet = last == null || gap >= NAV_GAP_MS
        if (quiet && ReplayOps.isWeb(url) && !ReplayOps.sameDoc(url, lastUrl) && steps.size < ReplayOps.MAX_STEPS) {
            val data = JSONObject().put("t", "nav").put("d", gap.coerceIn(0L, MAX_GAP_MS).toInt()).put("url", url.take(2000))
            steps += ReplayStep(data)
            lastStepAt = now
        }
        lastUrl = url
    }

    fun draft(): Macro = Macro(
        id = "",
        host = "",
        name = "",
        startUrl = startUrl,
        steps = steps.toList(),
        net = net.toList(),
        hosts = hosts.toSet(),
        kind = kind,
        reqs = ReplayReqOps.fit(reqs),
        skipped = skipped.toSet(),
        ws = ws && reqs.any { ReplayDyn.isFrame(it.data) },
    )

    private fun adOff(req: ReplayReq, host: String): ReplayReq {
        if (skipped.size < MAX_SKIPPED) skipped += host
        val copy = JSONObject(req.data.toString()).put("on", false)
        ReplayReqJson.block(copy, "ad")
        return ReplayReq(copy)
    }

    companion object {
        const val NAV_GAP_MS = 2000L
        private const val MAX_GAP_MS = 60_000L
        private const val MAX_SKIPPED = 50
    }
}
