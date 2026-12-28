package com.zerox00.browser.web

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.webkit.ScriptHandler
import com.zerox00.browser.camera.CameraStore
import com.zerox00.browser.replay.ReplayWire
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.SiteStore
import com.zerox00.browser.sound.Playable
import com.zerox00.browser.sound.SoundStore

class BrowserController(
    private val context: Context,
    private val sounds: SoundStore,
    private val baseConfig: MicConfig = MicConfig(),
    private val chooser: FilePicker? = null,
    private val downloads: Downloads? = null,
    private val fullscreen: Fullscreen? = null,
    private val chrome: PageChrome? = null,
    private val closer: (() -> Unit)? = null,
) {
    private var view: WebView? = null
    val pageUrl: String? get() = view?.url
    private var handler: ScriptHandler? = null
    private var bridged = false
    private var slot = 0
    private var foreground = true
    private var dead = false
    private var loaded: Playable? = null
    private var waiting: MutableList<(Playable?) -> Unit>? = null
    private val camera = CameraStore(context)
    private val gate = NoticeGate(SystemClock::elapsedRealtime)
    private val ui = Handler(Looper.getMainLooper())
    private var config = baseConfig
    private val limits = MicLimits(leadMs = baseConfig.leadMs.toLong(), tailMs = baseConfig.tailMs.toLong())
    private val session = MicSession(SystemClock::elapsedRealtime, limits)
    private val checker = Runnable { session.check(); sync() }
    private val pusher = pagePusher(::trusted, ui)
    private val cameraPusher = pagePusher(::trusted, ui, "camLoad")
    private val ghostLive = GhostLive(context)
    private var opened: Pair<Site, Set<String>>? = null
    private val cameraPrimer = CameraPrimer(camera, cameraPusher)
    val replay = ReplayWire(context, ::sync)
    var micState by mutableStateOf(MicState.IDLE)
        private set
    val notices = MicNotices(); var resumes by mutableStateOf(0); private set
    var loadFailed by mutableStateOf(false)
        private set
    val created: Boolean get() = view != null
    private fun trusted(): WebView? = view?.takeIf { page -> opened?.let { SiteFamily.trusts(it.second, page.url) } == true }
    val calling: Boolean get() = cameraPrimer.live || micState == MicState.OPEN || micState == MicState.PLAYING
    fun recall(call: String) { view?.evaluateJavascript("window.__recall&&window.__recall.$call", null) }
    fun stopSound() { view?.evaluateJavascript(STOP_SOUND, null); session.reset(); sync() }
    fun applyCamera() { if (cameraPrimer.changed()) { refreshGhost(false); cameraPrimer.update { view } } }
    private val inUse: Boolean get() = calling || replay.busy
    fun reload() {
        val current = view ?: return
        loadFailed = false
        current.reload()
    }

    fun create(site: Site): WebView {
        view?.let { return it }
        config = sounds.applyTo(baseConfig)
        withPlayable { }
        val taken = WebPool.take(context, site)
        slot = AccountSlots(context).current(site.key)
        val bases = SiteFamily.bases(SiteFamily.hostOf(site.url), site.key)
        val script = PageScript.build(context, config, camera, site, bases) + SiteSeen.watcher(context)
        handler = WebSetup.apply(taken, site, script, ::onGone, ::onFailed) { onVisible(site.id) }
        ghostLive.start(taken, site.key)
        opened = site to bases
        taken.webChromeClient = chrome?.also { it.bind(site) { PageScript.build(context, config, camera, site, bases) } } ?: chooser?.client()
        bridged = MicBridge.install(taken, bases, ::onSignal)
        NotifyBridge.install(taken, bases) { notify(site, it) }
        downloads?.attach(taken, bases)
        IconBridge.install(taken, bases, site)
        Recall.install(taken, bases, site.key); Stealth.install(taken, bases, site.key)
        replay.attach(taken, bases, site)
        taken.onResume()
        taken.tag = site.id
        view = taken
        return taken
    }

    private fun notify(site: Site, notice: PageNotice) {
        if (foreground || !gate.accept(notice) || SiteStore(context).find(site.id) == null) return
        Notifier.show(context, site, slot, notice)
    }

    private fun onFailed() { loadFailed = true }; private fun onGone() {
        dead = true
        closer?.invoke() ?: (context as? Activity)?.finish()
    }

    private fun discard(gone: WebView) {
        (gone.parent as? ViewGroup)?.removeView(gone)
        gone.destroy()
        handler = null
        view = null
    }

    fun snapshot(key: String) { view?.let { PageShots.capture(context, it, key) } }

    fun goBack(): Boolean {
        if (fullscreen?.exit() == true) return true
        val current = view ?: return false
        if (!current.canGoBack()) return false
        current.goBack()
        return true
    }
    fun cover(locked: Boolean) { view?.let { coverPage(it, locked) }; if (locked) { replay.pause(); session.reset(); sync() } }
    fun pause() {
        foreground = false
        if (!Notifier.enabled(context) && !replay.busy && !cameraPrimer.live && !CallRecord.recording) view?.onPause()
        SiteProfile.cookies(view).flush()
    }
    fun resume() {
        foreground = true
        session.retryAuto()
        notices.level = session.level
        resumes++
        Notifier.clear(context, view?.tag as? String, slot)
        view?.let { downloads?.watch(it); it.onResume() }
        GhostRotate.check(context) { applyChanges() }
    }
    private fun applyChanges() {
        val ghost = ghostLive.changed()
        val lens = cameraPrimer.changed()
        if (lens || ghost) refreshGhost(ghost)
        if (lens && !ghost) cameraPrimer.update { view }
    }

    fun refreshGhost(reload: Boolean) {
        val current = view ?: return
        val (site, bases) = opened ?: return
        handler?.remove()
        handler = WebSetup.refresh(current, site, PageScript.build(context, config, camera, site, bases))
        if (reload) current.reload()
    }

    fun destroy() {
        ui.removeCallbacks(checker)
        chooser?.cancel()
        fullscreen?.exit()
        chrome?.destroy()
        pusher.cancel(false)
        cameraPusher.cancel(false)
        if (dead) view?.let { discard(it) }
        handler?.remove()
        handler = null
        GhostWeb.restoreLanguage()
        view?.let {
            if (bridged) MicBridge.remove(it)
            NotifyBridge.remove(it)
            downloads?.detach(it)
            IconBridge.remove(it)
            Recall.remove(it)
            replay.detach(it)
            it.tag = null
            it.keepScreenOn = false
            WebPool.release(it, context.applicationContext)
        }
        view = null
        bridged = false
    }
    fun send(onResult: (SendResult) -> Unit) {
        val target = view ?: return onResult(SendResult.NO_PAGE)
        withPlayable { sound ->
            if (view !== target) return@withPlayable onResult(SendResult.NO_PAGE)
            if (sound == null) return@withPlayable onResult(SendResult.NO_SOUND)
            pushIfNeeded(target, sound) { outcome ->
                when (outcome) {
                    Pushed.READY -> dispatch(target, sound, onResult)
                    Pushed.MISSING -> onResult(SendResult.NO_HOOK)
                    Pushed.FAILED -> onResult(SendResult.NO_TRANSFER)
                }
            }
        }
    }

    private fun dispatch(target: WebView, sound: Playable, onResult: (SendResult) -> Unit) {
        if (session.busy) return onResult(SendResult.BUSY)
        when (session.level) {
            MicLevel.AUTO -> runAuto(target, sound, onResult)
            MicLevel.SEMI -> runSemi(target, sound, onResult)
            MicLevel.MANUAL -> runManual(target, sound, onResult)
        }
    }

    private fun runAuto(target: WebView, sound: Playable, onResult: (SendResult) -> Unit) {
        session.beginAuto()
        sync()
        target.evaluateJavascript(micCall("auto", "'none'", sound)) { answer ->
            if (answer == DRAFT) {
                session.reset()
                sync()
                return@evaluateJavascript runSemi(target, sound, onResult)
            }
            if (answer == CALL) {
                session.expectCall()
                sync()
                return@evaluateJavascript onResult(SendResult.SENT)
            }
            if (answer != NONE) return@evaluateJavascript onResult(SendResult.SENT)
            session.demote()
            sync()
            runSemi(target, sound, onResult)
        }
    }

    private fun runSemi(target: WebView, sound: Playable, onResult: (SendResult) -> Unit) {
        target.evaluateJavascript(micCall("semi", "'armed'", sound)) { answer ->
            val armed = answer != PLAYED
            session.expectPlayStart(if (armed) limits.armMs else limits.playStartMs)
            sync()
            onResult(if (armed) SendResult.ARMED else SendResult.SENT)
        }
    }

    private fun runManual(target: WebView, sound: Playable, onResult: (SendResult) -> Unit) {
        target.evaluateJavascript("!!(window.__mx&&window.__mx.live()>0)") { live ->
            if (live != "true") return@evaluateJavascript onResult(SendResult.NO_MIC)
            session.expectPlayStart()
            sync()
            target.evaluateJavascript(micCall("play", "''", sound), null)
            onResult(SendResult.SENT)
        }
    }

    private fun pushIfNeeded(target: WebView, sound: Playable, then: (Pushed) -> Unit) {
        val id = AdapterScript.quote(sound.id)
        target.evaluateJavascript("window.__mx?window.__mx.ready($id):'missing'") { answer ->
            when (answer) {
                "\"missing\"" -> then(Pushed.MISSING)
                "true" -> then(Pushed.READY)
                else -> pusher.push(sound.id, sound.bytes) { ok -> then(if (ok) Pushed.READY else Pushed.FAILED) }
            }
        }
    }

    private fun onVisible(siteId: String) {
        loadFailed = false
        session.reset()
        sync()
        prime()
        view?.let { target -> cameraPrimer.prime(target) { view === target } }
        view?.let { IconBridge.request(it, context) }
    }

    private fun prime() {
        if (!config.auto) return
        val target = view ?: return
        withPlayable { sound ->
            if (sound != null && view === target) pushIfNeeded(target, sound) { }
        }
    }
    private fun onSignal(signal: MicSignal) {
        SiteSeen.asked(view?.tag, signal.event)
        cameraPrimer.note(signal)
        notices.note(signal)
        session.onSignal(signal)
        sync()
    }
    private fun sync() {
        micState = session.state
        notices.level = session.level
        view?.keepScreenOn = inUse
        ui.removeCallbacks(checker)
        session.msUntilDeadline()?.takeIf { bridged }?.let { ui.postDelayed(checker, it) }
    }
    private fun withPlayable(then: (Playable?) -> Unit) {
        val want = sounds.pageId()
        val gain = sounds.gain()
        loaded?.takeIf { it.id == want && it.gain == gain }?.let { return then(it) }
        waiting?.let {
            it += then
            return
        }
        waiting = mutableListOf(then)
        Thread {
            val built = sounds.playableOrNull()
            ui.post {
                if (built != null) loaded = built
                val callbacks = waiting.orEmpty()
                waiting = null
                callbacks.forEach { it(built) }
            }
        }.apply { isDaemon = true }.start()
    }
}
