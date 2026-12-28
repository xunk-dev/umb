package com.zerox00.browser.replay

import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.webkit.JavaScriptReplyProxy
import com.zerox00.browser.R
import com.zerox00.browser.sites.Site
import com.zerox00.browser.web.GhostWeb
import com.zerox00.browser.web.SiteFamily
import com.zerox00.browser.web.sensitiveClip

data class ReplayConfirm(val macro: Macro, val hosts: List<String>)

data class ReplayNotice(val res: Int, val a: Int = 0, val b: Int = 0)

class ReplayWire(context: Context, private val onChange: () -> Unit = {}) {
    private val app = context.applicationContext
    private val store = ReplayStore(app)
    private val handler = Handler(Looper.getMainLooper())
    private var view: WebView? = null
    private var proxy: JavaScriptReplyProxy? = null
    private var session: ReplaySession? = null
    private var site: Site? = null
    private var bases: Set<String> = emptySet()
    private var host = ""
    private var current: Macro? = null
    private var extended = false
    private var extra: Set<String> = emptySet()
    private var runs = 0

    var ui by mutableStateOf(ReplayUi())
        private set

    var macros by mutableStateOf<List<Macro>>(emptyList())
        private set

    var confirm by mutableStateOf<ReplayConfirm?>(null)
        private set

    var fresh by mutableStateOf<Macro?>(null)
        private set

    var notice by mutableStateOf<ReplayNotice?>(null)
        private set

    var failText by mutableStateOf("")
        private set

    var plan by mutableStateOf<ReqPlan?>(null)
        private set

    var warn by mutableStateOf(false)
        private set

    var compare by mutableStateOf<CompareReport?>(null)
        private set

    private var comparing: Macro? = null

    var available by mutableStateOf(false)
        private set

    val busy: Boolean get() = session?.busy == true

    private val page = object : ReplayPage {
        override fun send(json: String) {
            runCatching { proxy?.postMessage(json) }
        }

        override fun load(url: String) {
            val target = view ?: return
            val key = site?.key.orEmpty()
            target.loadUrl(url, GhostWeb.headers(target.context, key))
        }

        override fun url(): String = view?.url.orEmpty()

        override fun tap(x: Float, y: Float, vw: Double) {
            view?.let { NativeTap.tap(it, x, y, vw) }
        }
    }

    private val events = object : ReplayEvents {
        override fun changed(ui: ReplayUi) = onUi(ui)

        override fun recorded(draft: Macro) = onRecorded(draft)

        override fun arm(ms: Long, token: Int) {
            handler.postDelayed({ session?.expire(token) }, ms)
        }
    }

    fun attach(target: WebView, allowed: Set<String>, owner: Site) {
        view = target
        bases = allowed
        site = owner
        host = SiteFamily.baseOf(SiteFamily.hostOf(owner.url))
        session = ReplaySession(page, events, SystemClock::elapsedRealtime, allowed)
        available = ReplayBridge.install(target, allowed, ::onMessage)
        macros = store.list(host)
    }

    fun detach(target: WebView) {
        handler.removeCallbacksAndMessages(null)
        session?.abort()
        ReplayBridge.remove(target)
        session = null
        view = null
        proxy = null
        current = null
        comparing = null
        extended = false
        ui = ReplayUi()
        available = false
        clearMessages()
    }

    fun record(kind: MacroKind = MacroKind.UI, ws: Boolean = false) {
        val start = view?.url.orEmpty().takeIf { ReplayOps.isWeb(it) } ?: site?.url ?: return
        clearMessages()
        comparing = null
        session?.startRecording(start, kind, ws)
    }

    fun recordAgain(id: String) {
        val macro = store.find(id) ?: return
        if (busy) return
        clearMessages()
        comparing = macro
        session?.startRecording(macro.startUrl, MacroKind.REQUESTS)
        if (!ReplayOps.sameDoc(view?.url.orEmpty(), macro.startUrl)) page.load(macro.startUrl)
    }

    fun applyCompare(chosen: List<Finding>) {
        val report = compare ?: return
        compare = null
        save(ReplayCompare.apply(report.macro, chosen))
    }

    fun stopRecording() {
        session?.stopRecording()
    }

    fun play(id: String) {
        val macro = store.find(id) ?: return
        if (busy) return
        val foreign = ReplayOps.foreignHosts(macro, bases)
        clearMessages()
        val loops = macro.loop?.optBoolean("on", true) == true
        extra = emptySet()
        if (foreign.isNotEmpty()) {
            confirm = ReplayConfirm(macro, foreign.sorted())
        } else if (macro.kind == MacroKind.REQUESTS || loops) {
            plan = ReplayReqPlan.build(macro, bases)
        } else {
            start(macro, emptySet())
        }
    }

    fun confirmSend() {
        val ready = plan ?: return
        plan = null
        start(ready.macro, extra)
    }

    fun confirmPlay() {
        val ask = confirm ?: return
        confirm = null
        extra = ask.hosts.toSet()
        if (ask.macro.kind == MacroKind.REQUESTS || ask.macro.loop?.optBoolean("on", true) == true) plan = ReplayReqPlan.build(ask.macro, bases) else start(ask.macro, extra)
    }

    fun pause() {
        session?.pause()
    }

    fun resume() {
        session?.resume()
    }

    fun stop() {
        session?.stop()
    }

    fun dismiss() {
        clearMessages()
        if (ui.mode == ReplayMode.DONE) session?.stop()
    }

    fun find(id: String): Macro? = store.find(id)

    fun save(macro: Macro) {
        if (macro.id.isEmpty() && fresh == null) return
        store.save(macro.copy(host = host))
        fresh = null
        macros = store.list(host)
        notice = ReplayNotice(R.string.replay_saved)
    }

    fun delete(id: String) {
        store.delete(id)
        macros = store.list(host)
    }

    fun export(bodies: Boolean = false) {
        val list = store.list(host)
        val clip = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        warn = false
        clip.setPrimaryClip(sensitiveClip("0x00-replay", store.export(host, bodies)))
        notice = ReplayNotice(R.string.replay_exported, list.size)
    }

    fun askBodies() {
        clearMessages()
        warn = true
    }

    fun import() {
        val clip = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = clip?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(app)?.toString().orEmpty()
        val result = store.import(text, host, bases)
        macros = store.list(host)
        notice = if (result.added == 0 && result.skipped == 0) {
            ReplayNotice(R.string.replay_import_invalid)
        } else {
            ReplayNotice(R.string.replay_imported, result.added, result.skipped)
        }
    }

    private fun start(macro: Macro, extra: Set<String>) {
        val target = view ?: return
        if (extra.isNotEmpty()) {
            extended = true
            ReplayBridge.install(target, bases + extra.map { SiteFamily.baseOf(it) }, ::onMessage)
        }
        val filled = store.fill(macro)
        current = filled
        runs = store.countRun(macro.id)
        session?.play(filled, extra)
    }

    private fun onMessage(text: String, reply: JavaScriptReplyProxy) {
        proxy = reply
        session?.onMessage(text)
    }

    private fun onUi(next: ReplayUi) {
        ui = next
        failText = if (next.mode == ReplayMode.FAILED) failLine(next) else ""
        val idle = next.mode == ReplayMode.IDLE || next.mode == ReplayMode.DONE
        val target = view
        if (idle && extended && target != null) {
            extended = false
            ReplayBridge.install(target, bases, ::onMessage)
        }
        if (next.mode == ReplayMode.DONE && runs >= 2 && current?.let(ReplayPool::missing) == true) {
            notice = ReplayNotice(R.string.replay_pool_hint)
        }
        onChange()
    }

    private fun failLine(next: ReplayUi): String {
        val macro = current ?: return ""
        if (macro.kind == MacroKind.REQUESTS) return macro.reqs.getOrNull(next.failIndex)?.let { ReplayReqOps.line(it) }.orEmpty()
        return macro.steps.getOrNull(next.failIndex)?.let { ReplayOps.summary(it) }.orEmpty()
    }

    private fun onRecorded(draft: Macro) {
        val base = comparing
        comparing = null
        if (base != null && draft.reqs.isNotEmpty()) {
            compare = ReplayCompare.run(base, draft)
            return
        }
        if (!ReplayReqOps.hasData(draft)) {
            notice = ReplayNotice(R.string.replay_empty)
            return
        }
        fresh = draft.copy(host = host, name = app.getString(R.string.replay_default_name, store.list(host).size + 1))
    }

    private fun clearMessages() {
        confirm = null
        notice = null
        fresh = null
        plan = null
        warn = false
        compare = null
    }
}
