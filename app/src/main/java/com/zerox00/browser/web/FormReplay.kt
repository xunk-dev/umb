package com.zerox00.browser.web

import android.app.Activity
import android.app.AlertDialog
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.WebView
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.zerox00.browser.R
import com.zerox00.browser.lock.LockGate
import java.io.File
import java.util.WeakHashMap
import org.json.JSONObject

internal object FormReplay {
    private const val NAME = "MxForm"
    private const val LIMIT = 200L * 1024 * 1024
    private const val FRESH_MS = 60_000L
    private const val STALL_MS = 15_000L
    private const val KEPT = 8

    class Form(val view: WebView, val id: String, val url: String, val from: String, val at: Long, val reply: JavaScriptReplyProxy)

    private class Transfer(val form: Form, val done: (Post?) -> Unit) {
        var file: File? = null
        var type = ""
        var size = 0L
    }

    private val forms = ArrayList<Form>()
    private val scripts = WeakHashMap<WebView, ScriptHandler>()
    private val clock = Handler(Looper.getMainLooper())
    private val stalled = Runnable { end(false) }
    private var transfer: Transfer? = null

    private fun supported() = WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) &&
        WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)

    fun install(view: WebView) {
        if (!supported()) return
        remove(view)
        val folder = File(view.context.cacheDir, "form")
        if (transfer == null) folder.deleteRecursively()
        val code = view.context.assets.open("zerox/media_post.js").bufferedReader().use { it.readText() }
        runCatching {
            WebViewCompat.addWebMessageListener(view, NAME, setOf("*")) { _, message, origin, _, reply ->
                runCatching { handle(view, JSONObject(message.data.orEmpty()), origin, reply, folder) }.onFailure { end(false) }
            }
            scripts[view] = WebViewCompat.addDocumentStartJavaScript(view, code, setOf("*"))
        }
    }

    fun remove(view: WebView) {
        if (!supported()) return
        scripts.remove(view)?.remove()
        forms.removeAll { it.view === view }
        if (transfer?.form?.view === view) end(false)
        WebViewCompat.removeWebMessageListener(view, NAME)
    }

    fun take(view: WebView, url: String): Form? {
        val target = url.substringBefore('#')
        val oldest = System.currentTimeMillis() - FRESH_MS
        val found = forms.lastOrNull { it.view === view && it.url == target && it.at >= oldest } ?: return null
        forms.remove(found)
        return found
    }

    fun approve(activity: Activity, page: String?, form: Form, go: () -> Unit) {
        val target = FileFetch.origin(form.url)
        if (target == form.from && target == FileFetch.origin(page)) return go()
        if (LockGate.locked || activity.isFinishing) return
        AlertDialog.Builder(activity)
            .setMessage(activity.getString(R.string.download_resend, Uri.parse(form.url).host.orEmpty()))
            .setPositiveButton(R.string.download_resend_yes) { _, _ -> go() }
            .setNegativeButton(R.string.editor_cancel, null)
            .show()
    }

    fun collect(form: Form, done: (Post?) -> Unit) {
        if (transfer != null) return done(null)
        transfer = Transfer(form, done)
        arm()
        runCatching { form.reply.postMessage(form.id) }.onFailure { end(false) }
    }

    private fun handle(view: WebView, json: JSONObject, origin: Uri, reply: JavaScriptReplyProxy, folder: File) {
        val id = json.getString("id")
        if (json.getString("t") == "form") {
            val from = FileFetch.origin(origin.toString()) ?: return
            forms.add(Form(view, id, json.getString("url"), from, System.currentTimeMillis(), reply))
            if (forms.size > KEPT) forms.removeAt(0)
            return
        }
        val current = transfer?.takeIf { it.form.id == id } ?: return
        arm()
        when (json.getString("t")) {
            "head" -> begin(current, json, folder)
            "part" -> append(current, json.getString("d"))
            "done" -> end(current.file?.length() == current.size)
            else -> end(false)
        }
    }

    private fun begin(current: Transfer, json: JSONObject, folder: File) {
        current.type = json.getString("type")
        current.size = json.getLong("size")
        if (current.size > LIMIT) return end(false)
        folder.mkdirs()
        current.file = File.createTempFile("body", null, folder)
    }

    private fun append(current: Transfer, data: String) {
        val file = current.file ?: return end(false)
        file.appendBytes(Base64.decode(data, Base64.DEFAULT))
        if (file.length() > current.size) end(false)
    }

    private fun arm() {
        clock.removeCallbacks(stalled)
        clock.postDelayed(stalled, STALL_MS)
    }

    private fun end(complete: Boolean) {
        val current = transfer ?: return
        transfer = null
        clock.removeCallbacks(stalled)
        val file = current.file
        if (complete && file != null) return current.done(Post(current.type, file, current.form.from))
        file?.delete()
        current.done(null)
    }
}
