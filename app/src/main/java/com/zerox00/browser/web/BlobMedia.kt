package com.zerox00.browser.web

import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.lock.LockGate
import java.io.File
import org.json.JSONObject

internal object BlobMedia {
    private const val NAME = "MxMedia"
    var offered by mutableStateOf<String?>(null)
        private set
    var progress by mutableStateOf<Int?>(null)
        private set
    private var total = 0L
    private var page: JavaScriptReplyProxy? = null
    private var script: ScriptHandler? = null
    private var sink: Downloads? = null
    private var file: File? = null
    private var type = ""
    private var expected = 1
    private val parts = mutableListOf<Part>()
    private var named: String? = null

    private fun supported() = WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) &&
        WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)

    fun install(view: WebView, bases: Set<String>, downloads: Downloads) {
        if (!supported()) return
        remove(view)
        sink = downloads
        val folder = File(view.context.cacheDir, "blob").apply { deleteRecursively() }
        val rules = bases.flatMap { listOf("https://$it", "https://*.$it") }.toSet()
        val code = kitScript(view.context, MEDIA_KIT, "media.js")
        runCatching {
            WebViewCompat.addWebMessageListener(view, NAME, rules) { _, message, _, mainFrame, reply ->
                if (mainFrame) runCatching { handle(JSONObject(message.data.orEmpty()), reply, folder) }.onFailure { fail() }
            }
            script = WebViewCompat.addDocumentStartJavaScript(view, code, rules)
        }
    }

    fun remove(view: WebView) {
        if (!supported()) return
        script?.remove()
        script = null
        page = null
        offered = null
        progress = null
        WebViewCompat.removeWebMessageListener(view, NAME)
    }

    fun pick(view: WebView, missed: () -> Unit) {
        view.evaluateJavascript("!!(window.__mxPick&&window.__mxPick())") { if (it != "true") missed() }
    }

    fun save(view: WebView, url: String, name: String, missed: () -> Unit) {
        val script = "!!(window.__mxSave&&window.__mxSave(${AdapterScript.quote(url)}))"
        view.evaluateJavascript(script) { if (it == "true") named = name else missed() }
    }

    fun answer(yes: Boolean) {
        val url = offered ?: return
        offered = null
        if (!yes) return
        if (url.startsWith("https://")) sink?.fetch(url) else page?.postMessage("get")
    }

    fun cancel() {
        page?.postMessage("stop")
        drop()
    }

    private fun handle(json: JSONObject, reply: JavaScriptReplyProxy, folder: File) {
        when (json.getString("t")) {
            "save" -> {
                page = reply
                reply.postMessage("get")
            }
            "refused" -> sink?.say(if (json.optString("why") == "locked") R.string.media_refused_locked else R.string.media_refused_once)
            "found" -> {
                page = reply
                offered = json.getString("url")
            }
            "started" -> sink?.say(R.string.download_started)
            "open" -> begin(json, folder)
            "data" -> append(json.getString("d"))
            "end" -> finish()
            "fail" -> fail()
        }
    }

    private fun begin(json: JSONObject, folder: File) {
        folder.mkdirs()
        type = json.getString("mime").substringBefore(';').ifEmpty { "application/octet-stream" }
        file = File.createTempFile("media", null, folder)
        total = json.optLong("size")
        expected = json.optInt("of", 1)
        progress = 0
        val given = json.optString("name")
        if (given.isNotEmpty()) named = FileName.clean(given)
    }

    private fun finish() {
        val done = file ?: return
        file = null
        progress = null
        parts.add(Part(done, type))
        if (parts.size < expected) return
        val ready = parts.toList()
        parts.clear()
        val given = named
        named = null
        val target = sink ?: return
        if (ready.size == 1 && given != null) {
            val fixed = if (given.endsWith(".bin")) given.removeSuffix("bin") + MseTracks.ending(type) else given
            target.keepFile(fixed, type, done)
        } else {
            MseTracks.deliver(ready, "media-${System.currentTimeMillis()}", target) { work -> Handler(Looper.getMainLooper()).post(work) }
        }
    }

    private fun append(data: String) {
        val target = file ?: return
        target.appendBytes(Base64.decode(data, Base64.DEFAULT))
        if (total > 0) progress = (target.length() * 100 / total).toInt().coerceAtMost(100)
    }

    private fun drop() {
        named = null
        parts.forEach { it.file.delete() }
        parts.clear()
        file?.delete()
        file = null
        progress = null
    }

    private fun fail() {
        drop()
        sink?.failed()
    }
}

@Composable
internal fun BlobOffer() {
    BlobProgress()
    if (BlobMedia.offered == null || LockGate.locked) return
    Dialog(onDismissRequest = { BlobMedia.answer(false) }) {
        Column(
            Modifier.fillMaxWidth().background(Theme.colors.background, RoundedCornerShape(24.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppText(stringResource(R.string.media_offer))
            Chip(stringResource(R.string.media_offer_yes), true, Modifier.fillMaxWidth()) { BlobMedia.answer(true) }
            Chip(stringResource(R.string.editor_cancel), false, Modifier.fillMaxWidth()) { BlobMedia.answer(false) }
        }
    }
}

@Composable
private fun BlobProgress() {
    val done = BlobMedia.progress ?: return
    if (LockGate.locked) return
    Dialog(onDismissRequest = {}) {
        Column(
            Modifier.fillMaxWidth().background(Theme.colors.background, RoundedCornerShape(24.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppText(stringResource(R.string.media_progress, done))
            Chip(stringResource(R.string.editor_cancel), false, Modifier.fillMaxWidth()) { BlobMedia.cancel() }
        }
    }
}
