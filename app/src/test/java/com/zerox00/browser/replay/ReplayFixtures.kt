package com.zerox00.browser.replay

import org.json.JSONObject

internal fun sel(id: String): JSONObject = JSONObject().put("id", id)

internal fun clickStep(id: String, delay: Int = 10): ReplayStep =
    ReplayStep(JSONObject().put("t", "click").put("d", delay).put("sel", sel(id)))

internal fun inputStep(id: String, value: String): ReplayStep =
    ReplayStep(JSONObject().put("t", "input").put("d", 20).put("sel", sel(id)).put("v", value))

internal fun navStep(url: String): ReplayStep = ReplayStep(JSONObject().put("t", "nav").put("d", 0).put("url", url))

internal fun sampleMacro(
    host: String = "a.com",
    name: String = "one",
    steps: List<ReplayStep> = listOf(clickStep("go")),
    net: List<NetEntry> = emptyList(),
    trusted: Boolean = false,
): Macro = Macro("", host, name, "https://$host/", steps, net, setOf(host), trusted, 0L)

internal class FakePage(var current: String = "https://a.com/") : ReplayPage {
    val sent = mutableListOf<JSONObject>()
    val loads = mutableListOf<String>()
    val taps = mutableListOf<Triple<Float, Float, Double>>()

    override fun send(json: String) {
        sent += JSONObject(json)
    }

    override fun load(url: String) {
        loads += url
    }

    override fun url(): String = current

    override fun tap(x: Float, y: Float, vw: Double) {
        taps += Triple(x, y, vw)
    }

    fun plays(): List<JSONObject> = sent.filter { it.optString("cmd") == "play" }

    fun commands(): List<String> = sent.map { it.optString("cmd") }
}

internal class FakeEvents : ReplayEvents {
    var ui = ReplayUi()
    val drafts = mutableListOf<Macro>()
    val armed = mutableListOf<Pair<Long, Int>>()

    override fun changed(ui: ReplayUi) {
        this.ui = ui
    }

    override fun recorded(draft: Macro) {
        drafts += draft
    }

    override fun arm(ms: Long, token: Int) {
        armed += ms to token
    }
}

internal class Harness(bases: Set<String> = setOf("a.com")) {
    var now = 0L
    val page = FakePage()
    val events = FakeEvents()
    val session = ReplaySession(page, events, { now }, bases)

    fun say(type: String, build: JSONObject.() -> Unit = {}) {
        session.onMessage(JSONObject().put("t", type).apply(build).toString())
    }

    fun expireLast() = session.expire(events.armed.last().second)
}
