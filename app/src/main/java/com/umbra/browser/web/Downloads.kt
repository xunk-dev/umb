package com.umbra.browser.web

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Base64
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.umbra.browser.R
import com.umbra.browser.downloads.DownloadStore
import com.umbra.browser.sites.SiteStore
import com.umbra.browser.sites.label
import java.io.OutputStream
import kotlin.concurrent.thread

class Downloads(private val activity: ComponentActivity) {
    private class Job(val name: String, val type: String, val site: String, val write: (OutputStream) -> Unit)

    private class Counting(private val out: OutputStream) : OutputStream() {
        var count = 0L

        override fun write(b: Int) {
            out.write(b)
            count++
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            out.write(b, off, len)
            count += len
        }
    }

    private val log by lazy { DownloadStore(activity.applicationContext) }
    private var watched: WebView? = null

    private val queue = ArrayDeque<Job>()
    private var current: Job? = null
    private var blobName: String? = null
    private var blobMime = ""
    private val launcher =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val target = result.data?.data.takeIf { result.resultCode == Activity.RESULT_OK }
            val job = current
            current = null
            if (target != null && job != null) save(target, job)
            next()
        }

    fun attach(view: WebView, bases: Set<String>) {
        watched = view
        listen(view, bases)
        val cookies = SiteProfile.cookies(view)
        view.setDownloadListener { url, agent, disposition, mime, _ ->
            val type = mime.orEmpty().ifEmpty { "application/octet-stream" }
            val name = URLUtil.guessFileName(url, disposition, type)
            when {
                url.startsWith("https://") -> ask(name, type) { FileFetch.copy(url, agent, it, cookies) }
                url.startsWith("data:") -> keep(url, name, type)
                url.startsWith("blob:") -> readBlob(view, url, name, type)
                url.startsWith("http://") -> toast(R.string.download_insecure)
                else -> toast(R.string.download_failed)
            }
        }
    }

    fun watch(view: WebView) {
        watched = view
    }

    fun detach(view: WebView) {
        if (watched === view) watched = null
        view.setDownloadListener(null)
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.removeWebMessageListener(view, NAME)
        }
    }

    private fun listen(view: WebView, bases: Set<String>) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return
        val rules = (bases + RequestFilter.ASSET_HOST).flatMap { listOf("https://$it", "https://*.$it") }.toSet()
        WebViewCompat.removeWebMessageListener(view, NAME)
        WebViewCompat.addWebMessageListener(view, NAME, rules) { _, message, _, mainFrame, _ ->
            val name = blobName
            if (!mainFrame || name == null) return@addWebMessageListener
            blobName = null
            keep(message.data.orEmpty(), name, blobMime)
        }
    }

    private fun readBlob(view: WebView, url: String, name: String, type: String) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            return toast(R.string.download_failed)
        }
        blobName = name
        blobMime = type
        val script = "fetch(${AdapterScript.quote(url)}).then(function(r){return r.blob()}).then(function(b){" +
            "if(b.size>$LIMIT)return $NAME.postMessage('');var f=new FileReader();" +
            "f.onload=function(){$NAME.postMessage(f.result)};f.readAsDataURL(b)})" +
            ".catch(function(){$NAME.postMessage('')})"
        view.evaluateJavascript(script, null)
    }

    private fun keep(dataUrl: String, name: String, type: String) {
        val encoded = FileFetch.decodable(dataUrl) ?: return toast(R.string.download_failed)
        val known = MimeTypeMap.getSingleton().getExtensionFromMimeType(type)
        val fixed = if (known != null && name.endsWith(".bin")) name.removeSuffix("bin") + known else name
        ask(fixed, type) { it.write(Base64.decode(encoded, Base64.DEFAULT)) }
    }

    private fun ask(name: String, type: String, write: (OutputStream) -> Unit) {
        queue.addLast(Job(name, type, siteLabel(), write))
        next()
    }

    private fun next() {
        if (current != null) return
        val job = queue.removeFirstOrNull() ?: return
        current = job
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(job.type)
            .putExtra(Intent.EXTRA_TITLE, job.name)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        try {
            launcher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            current = null
            toast(R.string.download_failed)
            next()
        }
    }

    private fun siteLabel(): String {
        val id = watched?.tag as? String ?: return ""
        return SiteStore(activity.applicationContext).find(id)?.label(activity).orEmpty()
    }

    private fun persist(target: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            activity.applicationContext.contentResolver.takePersistableUriPermission(target, flags)
        } catch (e: SecurityException) {
            return
        }
    }

    private fun save(target: Uri, job: Job) {
        val resolver = activity.applicationContext.contentResolver
        persist(target)
        val id = log.begin(job.name, job.site, job.type)
        thread {
            var size = 0L
            val done = try {
                resolver.openOutputStream(target)?.use { out ->
                    val counted = Counting(out)
                    job.write(counted)
                    size = counted.count
                } != null
            } catch (e: Exception) {
                false
            }
            if (!done) runCatching { DocumentsContract.deleteDocument(resolver, target) }
            log.end(id, done, size, target.toString())
            activity.runOnUiThread { toast(if (done) R.string.download_saved else R.string.download_failed) }
        }
    }

    private fun toast(text: Int) {
        Toast.makeText(activity.applicationContext, text, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val NAME = "MxFile"
        const val LIMIT = 32 * 1024 * 1024
    }
}
