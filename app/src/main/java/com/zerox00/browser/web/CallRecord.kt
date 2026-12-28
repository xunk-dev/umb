package com.zerox00.browser.web

import android.util.Base64
import android.webkit.WebView
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.zerox00.browser.CapsuleConfirm
import com.zerox00.browser.CapsuleIcon
import com.zerox00.browser.R
import java.io.File
import org.json.JSONObject

internal object CallRecord {
    private const val NAME = "MxCall"
    var live by mutableStateOf(false)
        private set
    var recording by mutableStateOf(false)
        private set
    private var page: JavaScriptReplyProxy? = null
    private var script: ScriptHandler? = null
    private var file: File? = null
    private var app: android.content.Context? = null

    private fun supported() = WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) &&
        WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)

    fun install(view: WebView, bases: Set<String>) {
        if (!supported()) return
        remove(view)
        RecordPrefs.load(view.context)
        app = view.context.applicationContext
        val rules = bases.flatMap { listOf("https://$it", "https://*.$it") }.toSet()
        val code = view.context.assets.open("zerox/call.js").bufferedReader().use { it.readText() }
        val context = view.context.applicationContext
        runCatching {
            WebViewCompat.addWebMessageListener(view, NAME, rules) { _, message, _, mainFrame, reply ->
                if (mainFrame) runCatching { handle(JSONObject(message.data.orEmpty()), reply, context) }
            }
            script = WebViewCompat.addDocumentStartJavaScript(view, code, rules)
        }
    }

    fun remove(view: WebView) {
        if (!supported()) return
        finish()
        script?.remove()
        script = null
        page = null
        live = false
        WebViewCompat.removeWebMessageListener(view, NAME)
    }

    fun toggle() {
        page?.postMessage(if (recording) "stop" else "start")
    }

    private fun handle(json: JSONObject, reply: JavaScriptReplyProxy, context: android.content.Context) {
        when (json.getString("t")) {
            "ready" -> {
                finish()
                page = reply
                live = false
            }
            "live" -> changed(json.getBoolean("on"))
            "started" -> {
                if (!Recordings.hasRoom(context)) {
                    reply.postMessage("stop")
                    return Recordings.say(context, R.string.lib_full)
                }
                file = Recordings.create(context, "call", "webm")
                recording = true
                RecordService.begin(context)
            }
            "data" -> {
                file?.appendBytes(Base64.decode(json.getString("d"), Base64.DEFAULT))
                if (!Recordings.hasRoom(context)) reply.postMessage("stop")
            }
            "end" -> finish()
            "fail" -> Recordings.say(context, R.string.download_failed)
        }
    }

    private fun changed(on: Boolean) {
        live = on
        val context = app ?: return
        RecordPrefs.load(context)
        if (!on || !RecordPrefs.auto || recording) return
        toggle()
        Toast.makeText(context, R.string.record_auto_started, Toast.LENGTH_LONG).show()
    }

    private fun finish() {
        val done = file ?: return
        file = null
        recording = false
        val context = app ?: return
        RecordService.end(context)
        if (done.length() == 0L) {
            done.delete()
            return
        }
        Gallery.publish(context, done)
        Recordings.say(context, R.string.lib_saved)
    }
}

@Composable
internal fun CallButton(modifier: Modifier) {
    var asking by remember { mutableStateOf(false) }
    if (CallRecord.recording) {
        Chip(stringResource(R.string.call_stop), true, modifier) { CallRecord.toggle() }
    } else if (CallRecord.live && RecordPrefs.callButton) {
        Chip(stringResource(R.string.call_start), false, modifier) { asking = true }
    }
    if (asking) {
        CapsuleConfirm(
            CapsuleIcon.MIC, stringResource(R.string.call_start), stringResource(R.string.call_consent),
            stringResource(R.string.call_agree),
            onYes = {
                asking = false
                CallRecord.toggle()
            },
            onNo = { asking = false },
        )
    }
}
