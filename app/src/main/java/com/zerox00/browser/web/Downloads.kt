package com.zerox00.browser.web

import android.webkit.CookieManager
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Base64
import android.webkit.MimeTypeMap
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.zerox00.browser.R
import com.zerox00.browser.downloads.DownloadStore
import com.zerox00.browser.lock.LockGate
import com.zerox00.browser.sites.SiteStore
import com.zerox00.browser.sites.label
import java.io.File
import java.io.OutputStream
import java.util.UUID
import kotlin.concurrent.thread

internal class Source(val agent: String?, val cookies: CookieManager)

class Downloads(private val activity: ComponentActivity) {
    internal fun source(): Source = Source(watched?.settings?.userAgentString, SiteProfile.cookies(watched))

    internal fun fetch(url: String) {
        watched?.let { grab(it, url, SiteProfile.cookies(it)) }
    }

    private fun stage(url: String, agent: String?, disposition: String?, type: String?, cookies: CookieManager, post: Post? = null) {
        val app = activity.applicationContext
        toast(R.string.download_started)
        val referer = post?.origin ?: FileFetch.origin(watched?.url)
        thread {
            val got = runCatching { download(File(app.cacheDir, "staged"), url, Source(agent, cookies), referer, post) }.getOrNull()
            activity.runOnUiThread {
                if (got == null) return@runOnUiThread toast(R.string.download_failed)
                val (file, meta) = got
                val (name, kind) = choose(meta.disposition ?: disposition, meta.url, meta.type ?: type)
                keepFile(name, kind, file)
            }
        }
    }

    private fun download(folder: File, url: String, from: Source, referer: String?, post: Post?): Pair<File, Fetched> {
        folder.mkdirs()
        val target = File.createTempFile("file", null, folder)
        return runCatching { target to target.outputStream().use { FileFetch.copy(url, from.agent, it, from.cookies, referer, post) } }
            .onFailure { target.delete() }
            .also { post?.body?.delete() }
            .getOrThrow()
    }

    private fun choose(disposition: String?, url: String, type: String?): Pair<String, String> {
        val types = MimeTypeMap.getSingleton()
        return FileName.choose(disposition, url, type, types::getExtensionFromMimeType, types::getMimeTypeFromExtension)
    }

    internal fun keepFile(name: String, type: String, file: File) {
        ask(name, type, { file.delete() }) { out ->
            file.inputStream().use { it.copyTo(out) }
            file.delete()
        }
    }

    internal fun failed() = toast(R.string.media_failed)

    internal fun say(text: Int) = toast(text)

    private class Job(
        val name: String,
        val type: String,
        val site: String,
        val discard: () -> Unit,
        val write: (OutputStream) -> Unit,
    )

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
    private val blobs = HashMap<String, Pair<String, String>>()
    private val launcher =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val target = result.data?.data
                ?.takeIf { result.resultCode == Activity.RESULT_OK && it.scheme == ContentResolver.SCHEME_CONTENT }
            val job = current
            current = null
            if (target != null && job != null) save(target, job) else job?.discard?.invoke()
            next()
        }

    fun attach(view: WebView, bases: Set<String>) {
        watched = view
        LiveRecord.sink = this
        BlobMedia.install(view, bases, this)
        FormReplay.install(view)
        CallRecord.install(view, bases)
        listen(view, bases)
        val cookies = SiteProfile.cookies(view)
        view.setOnLongClickListener {
            val hit = view.hitTestResult
            val found = hit.extra.orEmpty()
            val secure = found.startsWith("https://")
            val image = hit.type == WebView.HitTestResult.IMAGE_TYPE || hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
            val link = hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE && FILE_LINK.containsMatchIn(found)
            if (secure && link) grab(view, found, cookies)
            else if (hit.type != WebView.HitTestResult.EDIT_TEXT_TYPE) {
                BlobMedia.pick(view) { if (secure && image) grab(view, found, cookies) }
            }
            secure && (image || link)
        }
        view.setDownloadListener { url, agent, disposition, mime, _ ->
            val (name, type) = choose(disposition, url, mime)
            when {
                url.startsWith("https://") -> secure(view, url, agent, disposition, mime, cookies)
                url.startsWith("data:") -> keep(url, name, type)
                url.startsWith("blob:") -> BlobMedia.save(view, url, name) { readBlob(view, url, name, type) }
                url.startsWith("http://") -> toast(R.string.download_insecure)
                else -> toast(R.string.download_failed)
            }
        }
    }

    private fun secure(view: WebView, url: String, agent: String?, disposition: String?, mime: String?, cookies: CookieManager) {
        val form = FormReplay.take(view, url) ?: return stage(url, agent, disposition, mime, cookies)
        FormReplay.approve(activity, view.url, form) {
            FormReplay.collect(form) { post ->
                if (post == null) toast(R.string.download_failed) else stage(url, agent, disposition, mime, cookies, post)
            }
        }
    }

    private fun grab(view: WebView, url: String, cookies: CookieManager) {
        stage(url, view.settings.userAgentString, null, null, cookies)
    }

    fun resume() = next()

    fun listenPopup(view: WebView) {
        val cookies = SiteProfile.cookies(view)
        view.setDownloadListener { url, agent, disposition, mime, _ ->
            if (url.startsWith("https://")) stage(url, agent, disposition, mime, cookies)
            else toast(R.string.download_failed)
        }
    }

    fun watch(view: WebView) {
        watched = view
    }

    fun detach(view: WebView) {
        if (watched === view) watched = null
        CallRecord.remove(view)
        BlobMedia.remove(view)
        FormReplay.remove(view)
        view.setDownloadListener(null)
        view.setOnLongClickListener(null)
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.removeWebMessageListener(view, NAME)
        }
    }

    private fun listen(view: WebView, bases: Set<String>) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return
        val rules = (bases + RequestFilter.ASSET_HOST).flatMap { listOf("https://$it", "https://*.$it") }.toSet()
        WebViewCompat.removeWebMessageListener(view, NAME)
        WebViewCompat.addWebMessageListener(view, NAME, rules) { _, message, _, mainFrame, _ ->
            if (!mainFrame) return@addWebMessageListener
            val data = message.data.orEmpty()
            val (name, type) = blobs.remove(data.substringBefore('|')) ?: return@addWebMessageListener
            keep(data.substringAfter('|'), name, type)
        }
    }

    private fun readBlob(view: WebView, url: String, name: String, type: String) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            return toast(R.string.download_failed)
        }
        if (blobs.size >= MAX_PENDING) blobs.clear()
        val id = UUID.randomUUID().toString()
        blobs[id] = name to type
        val script = "fetch(${AdapterScript.quote(url)}).then(function(r){return r.blob()}).then(function(b){" +
            "if(b.size>$LIMIT)return $NAME.postMessage('$id|');var f=new FileReader();" +
            "f.onload=function(){$NAME.postMessage('$id|'+f.result)};f.readAsDataURL(b)})" +
            ".catch(function(){$NAME.postMessage('$id|')})"
        view.evaluateJavascript(script, null)
    }

    private fun keep(dataUrl: String, name: String, type: String) {
        val encoded = FileFetch.decodable(dataUrl) ?: return toast(R.string.download_failed)
        ask(name, type) { it.write(Base64.decode(encoded, Base64.DEFAULT)) }
    }

    private fun ask(name: String, type: String, discard: () -> Unit = {}, write: (OutputStream) -> Unit) {
        if (queue.size >= MAX_PENDING) {
            discard()
            return toast(R.string.download_failed)
        }
        queue.addLast(Job(name, type, siteLabel(), discard, write))
        next()
    }

    private fun next() {
        if (current != null || LockGate.locked) return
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
        val FILE_LINK = Regex("\\.(pdf|docx?|xlsx?|pptx?|od[tsp]|rtf|zip|rar|7z|tar|t?gz|bz2|xz|zst|apk|apks|xapk|iso|exe|msi|dmg|torrent|json|xml|svg|heic|avif|bmp|srt|vtt|csv|txt|epub|mp4|m4v|mov|mkv|webm|mp3|m4a|aac|flac|opus|ogg|wav|jpe?g|png|gif|webp)(\\?|$)", RegexOption.IGNORE_CASE)
        const val NAME = "MxFile"
        const val LIMIT = 32 * 1024 * 1024
        const val MAX_PENDING = 5
    }
}
