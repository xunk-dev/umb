package com.zerox00.browser.replay

import com.zerox00.browser.web.SiteFamily
import org.json.JSONException
import org.json.JSONObject

internal class ReplaySession(
    private val page: ReplayPage,
    private val events: ReplayEvents,
    private val clock: () -> Long,
    private val bases: Set<String>,
) {
    private var allowed: Set<String> = bases
    private var mode = ReplayMode.IDLE
    private var token = 0
    private var waiting = false
    private var rec = ReplayRecording()
    private var macro: Macro? = null
    private var index = 0
    private var inFlight = false
    private var stale = false
    private var navPending = -1
    private var manual = false
    private var failIndex = -1
    private var failWhy = ""
    private val run = ReplayReqRun()
    private val loops = ReplayLoopRun()
    private val live: ReplayRecording? get() = if (mode == ReplayMode.RECORDING) rec else null

    val busy: Boolean
        get() = mode == ReplayMode.RECORDING || mode == ReplayMode.PLAYING || mode == ReplayMode.PAUSED || mode == ReplayMode.FAILED

    fun ui(): ReplayUi {
        val kind = if (mode == ReplayMode.RECORDING) rec.kind else macro?.kind ?: MacroKind.UI
        return ReplayUi(mode, run.at(macro, index), run.shown(macro), rec.steps.size, failIndex, failWhy, manual, kind, run.status, run.failStatus, run.field, rec.reqs.size, loops.iter, loops.max, run.report)
    }

    fun startRecording(url: String, kind: MacroKind = MacroKind.UI, ws: Boolean = false) {
        if (busy) return
        rec = ReplayRecording(url, kind, allowed, ws)
        mode = ReplayMode.RECORDING
        send(JSONObject().put("cmd", "rec").put("cont", false).put("count", 0))
        if (kind == MacroKind.REQUESTS) send(rec.recCommand())
        publish()
    }

    fun stopRecording() {
        if (mode != ReplayMode.RECORDING || rec.stopping) return
        rec.stopping = true
        send(JSONObject().put("cmd", "stopRec"))
        if (rec.kind == MacroKind.REQUESTS) send(JSONObject().put("cmd", "stopReq"))
        arm(STOP_MS)
    }

    fun play(target: Macro, extra: Set<String> = emptySet()) {
        if (busy) return
        allowed = bases + extra.map { SiteFamily.baseOf(it) }
        clearPlay()
        macro = target
        loops.begin(target, clock())
        mode = ReplayMode.PLAYING
        val start = target.startUrl
        when {
            !allows(start) -> failNow("refused")
            ReplayOps.sameDoc(page.url(), start) -> sendPlay()
            else -> {
                page.load(start)
                arm(LOAD_MS)
            }
        }
        publish()
    }

    fun pause() {
        if (mode != ReplayMode.PLAYING) return
        mode = ReplayMode.PAUSED
        send(JSONObject().put("cmd", "pause"))
        publish()
    }

    fun resume() {
        if (mode != ReplayMode.PAUSED && mode != ReplayMode.FAILED) return
        val redo = stale || mode == ReplayMode.FAILED
        val keep = !stale
        if (manual && stale && macro?.kind != MacroKind.REQUESTS) index++
        manual = false
        failIndex = -1
        failWhy = ""
        mode = ReplayMode.PLAYING
        if (redo) sendPlay(keep) else send(JSONObject().put("cmd", "resume"))
        publish()
    }

    fun stop() {
        if (mode == ReplayMode.RECORDING) return stopRecording()
        if (mode == ReplayMode.IDLE) return
        send(JSONObject().put("cmd", "stop"))
        clearPlay()
        mode = ReplayMode.IDLE
        publish()
    }

    fun abort() {
        send(JSONObject().put("cmd", "stop"))
        send(JSONObject().put("cmd", "stopRec"))
        send(JSONObject().put("cmd", "stopReq"))
        clearPlay()
        mode = ReplayMode.IDLE
        token++
    }

    fun expire(expected: Int) {
        if (expected != token) return
        if (mode == ReplayMode.RECORDING && rec.stopping) {
            finishRecording()
        } else if (mode == ReplayMode.PLAYING && waiting) {
            failNow("noresponse")
        }
        publish()
    }

    fun onMessage(text: String) {
        val msg = try {
            JSONObject(text)
        } catch (e: JSONException) {
            return
        }
        when (msg.optString("t")) {
            "hello" -> onHello(msg.optString("url"))
            "step" -> live?.addStep(msg.optJSONObject("s"), clock())
            "net" -> live?.addNet(msg.optJSONObject("n"))
            "req" -> live?.addReq(msg.optJSONObject("r"))
            "wsFrame" -> live?.addFrame(msg.optJSONObject("f"))
            "recStopped" -> {
                if (mode == ReplayMode.RECORDING && rec.stopped()) finishRecording()
            }
            else -> {
                if (mode == ReplayMode.PLAYING || mode == ReplayMode.PAUSED) onPlayMessage(msg)
            }
        }
        publish()
    }

    private fun onHello(url: String) {
        waiting = false
        when (mode) {
            ReplayMode.RECORDING -> helloWhileRecording(url)
            ReplayMode.PLAYING -> {
                resolveIndex()
                sendPlay()
            }
            ReplayMode.PAUSED, ReplayMode.FAILED -> {
                resolveIndex()
                stale = true
            }
            else -> Unit
        }
    }

    private fun helloWhileRecording(url: String) {
        if (rec.stopping) return finishRecording()
        rec.hello(url, clock())
        send(JSONObject().put("cmd", "rec").put("cont", true).put("count", rec.steps.size))
        if (rec.kind == MacroKind.REQUESTS) send(rec.recCommand())
    }

    private fun finishRecording() {
        val draft = rec.draft()
        mode = ReplayMode.IDLE
        token++
        rec = ReplayRecording()
        publish()
        events.recorded(draft)
    }

    private fun onPlayMessage(msg: JSONObject) {
        waiting = false
        val at = msg.optInt("i")
        when (msg.optString("t")) {
            "prog", "reqProg" -> {
                index = at
                inFlight = true
            }
            "did", "reqDid" -> {
                index = at + 1
                inFlight = false
                run.sent(msg)
                if (msg.optString("t") == "reqDid") loops.counted()
            }
            "loopProg", "loopDone" -> loops.onMessage(msg)

            "nav" -> onNav(msg.optString("url"), at)
            "tap" -> onTap(msg)
            "manual", "reqManual" -> {
                mode = ReplayMode.PAUSED
                manual = true
                index = at
                inFlight = true
                run.asked(msg)
            }
            "fail", "reqFail", "waitFail" -> {
                index = at
                inFlight = false
                run.failed(msg)
                failNow(msg.optString("why").take(30))
            }
            "done", "reqDone" -> {
                mode = ReplayMode.DONE
                index = size()
                inFlight = false
            }
        }
    }

    private fun onNav(url: String, at: Int) {
        index = at
        if (!allows(url)) return failNow("refused")
        navPending = at
        inFlight = false
        page.load(url)
        arm(LOAD_MS)
    }

    private fun onTap(msg: JSONObject) {
        val vw = msg.optDouble("vw", 0.0)
        if (macro?.trusted != true || vw <= 0.0) return failNow("tapfail")
        page.tap(msg.optDouble("x").toFloat(), msg.optDouble("y").toFloat(), vw)
        send(JSONObject().put("cmd", "ack"))
    }

    private fun resolveIndex() {
        val target = macro ?: return
        if (navPending >= 0) {
            index = navPending + 1
            navPending = -1
        } else if (inFlight && run.ran(target, index)) {
            index++
        }
        index = loops.advance(index)
        inFlight = false
    }

    private fun sendPlay(keep: Boolean = false) {
        val target = macro ?: return
        if (index >= size()) {
            mode = ReplayMode.DONE
            return
        }
        stale = false
        if (loops.expired(clock())) return failNow("timecap")
        val cmd = if (target.kind == MacroKind.REQUESTS) run.command(target, index, allowed, keep) else run.uiCommand(target, index)
        send(loops.apply(cmd, clock()))
        arm(START_MS)
    }

    private fun size(): Int = macro?.let { run.size(it) } ?: 0

    private fun failNow(why: String) {
        mode = ReplayMode.FAILED
        failIndex = index
        failWhy = why
        waiting = false
        send(JSONObject().put("cmd", "stop"))
    }

    private fun allows(url: String): Boolean = ReplayOps.isWeb(url) && SiteFamily.allows(allowed, SiteFamily.hostOf(url))

    private fun clearPlay() {
        macro = null
        index = 0
        inFlight = false
        stale = false
        navPending = -1
        manual = false
        failIndex = -1
        failWhy = ""
        waiting = false
        run.reset()
        loops.reset()
    }

    private fun arm(ms: Long) {
        waiting = true
        token++
        events.arm(ms, token)
    }

    private fun send(json: JSONObject) = page.send(json.toString())

    private fun publish() = events.changed(ui())

    private companion object {
        const val STOP_MS = 1500L
        const val LOAD_MS = 20_000L
        const val START_MS = 6000L
    }
}
