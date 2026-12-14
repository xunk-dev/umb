package com.umbra.browser.web

import android.content.Context
import android.os.Handler
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umbra.browser.camera.CameraStore
import com.umbra.browser.ghost.GhostStore
import com.umbra.browser.sites.Site
import com.umbra.browser.sound.Playable
import com.umbra.browser.sound.SoundStore

internal const val NONE = "\"none\""
internal const val DRAFT = "\"draft\""
internal const val PLAYED = "\"played\""
internal const val CALL = "\"call\""

enum class SendResult { SENT, ARMED, BUSY, NO_MIC, NO_SOUND, NO_HOOK, NO_TRANSFER, NO_PAGE }

internal enum class Pushed { READY, MISSING, FAILED }

class MicNotices {
    var level by mutableStateOf(MicLevel.AUTO)
    var unsure by mutableStateOf(0)
        private set

    internal fun note(signal: MicSignal) {
        if (signal.event == MicEvent.UNSURE) unsure++
    }
}

internal fun SoundStore.applyTo(base: MicConfig): MicConfig {
    val entry = active() ?: return base
    val cut = entry.isCut
    return base.copy(
        gain = entry.gain / 100.0,
        fromMs = if (cut) 0L else entry.rangeStartMs,
        toMs = if (cut) 0L else entry.rangeEndMs,
    )
}

internal fun SoundStore.playableOrNull(): Playable? = try {
    playable()
} catch (e: Exception) {
    null
} catch (e: OutOfMemoryError) {
    null
}

internal fun micCall(name: String, missing: String, sound: Playable): String {
    val args = "${sound.gain / 100.0},${sound.fromMs / 1000.0},${sound.toMs / 1000.0}"
    return "window.__mx&&window.__mx.$name?window.__mx.$name($args):$missing"
}

internal fun pagePusher(view: () -> WebView?, ui: Handler, fn: String = "load"): SoundPusher = SoundPusher(
    run = { script, answer -> view()?.evaluateJavascript(script) { answer(it) } ?: answer(null) },
    later = { delayMs, task -> ui.postDelayed(task, delayMs) },
    fn = fn,
)

internal class GhostLive(private val context: Context) {
    private var mark = -1L
    private var view: WebView? = null
    private var key = ""

    fun start(target: WebView, siteKey: String) {
        view = target
        key = siteKey
        mark = GhostStore(context).revision()
    }

    fun changed(): Boolean {
        GhostRotate.check(context)
        view?.let { GhostWeb.applyLanguage(it, GhostStore(context).loadFor(key).acceptLanguage()) }
        val now = GhostStore(context).revision()
        if (now == mark) return false
        mark = now
        return true
    }
}

internal object PageScript {
    fun build(context: Context, config: MicConfig, camera: CameraStore, site: Site, bases: Collection<String>): String {
        val trust = bases.joinToString(",", "window.__mxTrust=[", "];\n") { AdapterScript.quote(it) }
        val profile = GhostStore(context).loadFor(site.key)
        val ghost = profile.script(ProxyRoute.wanted() || VpnGuard.enabled)
        return trust + config.prefix() + CameraConfig.prefix(camera) + ghost +
            AdapterScript.prefix(context, site.key) + HookScript.load(context, ghost.isNotEmpty()) + "\n" + PageCss.script(site) + PageViewport.script(site, profile) + NotifyBridge.script(context)
    }
}

internal class CameraPrimer(
    private val camera: CameraStore,
    private val pusher: SoundPusher,
    private val ui: Handler,
) {
    var live = false
        private set
    private var mark = stamp()

    fun note(signal: MicSignal) {
        if (signal.event == MicEvent.CAM_OPEN) live = true
        if (signal.event == MicEvent.CAM_CLOSE) live = false
    }

    fun changed(): Boolean {
        val now = stamp()
        if (now == mark) return false
        mark = now
        live = false
        return true
    }

    private fun stamp(): String = "${camera.enabled()}:${camera.entry()?.id}:${camera.look()}"

    fun prime(target: WebView, stillCurrent: () -> Boolean) {
        live = false
        if (!camera.enabled()) return
        val entry = camera.entry() ?: return
        val id = AdapterScript.quote(entry.id)
        target.evaluateJavascript("window.__mx&&window.__mx.camReady?window.__mx.camReady($id):'missing'") { answer ->
            if (answer == "true" || answer == "\"missing\"" || !stillCurrent()) return@evaluateJavascript
            Thread {
                val bytes = camera.bytes(entry)
                ui.post {
                    if (bytes != null && stillCurrent()) pusher.push(entry.id, bytes) { }
                }
            }.apply { isDaemon = true }.start()
        }
    }
}
