package com.zerox00.browser.web

import android.view.Gravity
import android.graphics.drawable.GradientDrawable
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Bitmap
import android.view.WindowManager
import com.zerox00.browser.lock.LockGate
import com.zerox00.browser.lock.LockStore
import android.content.DialogInterface
import android.net.Uri
import android.os.Message
import com.zerox00.browser.sites.Site
import android.webkit.ConsoleMessage
import android.webkit.GeolocationPermissions
import android.view.View
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import java.lang.ref.WeakReference
import android.widget.EditText

class PageChrome(
    private val activity: Activity,
    private val fullscreen: Fullscreen,
    private val files: WebChromeClient?,
) : WebChromeClient() {
    private var dialog: AlertDialog? = null
    private var waiting: JsResult? = null
    val progress = LoadProgress()
    private val blankPoster by lazy { Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888) }

    override fun getDefaultVideoPoster(): Bitmap = blankPoster

    var traceKey = ""
    var downloads: Downloads? = null
    private val popups = Popups(activity, files) { downloads?.listenPopup(it) }

    fun bind(site: Site, script: () -> String) {
        traceKey = site.id
        popups.bind(site, script)
    }

    fun closePopup() = popups.close()

    private var shown: WeakReference<WebView>? = null

    fun leaving() = CodeWait.note(popups.isOpen, shown?.get())

    override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean =
        popups.open(view, isUserGesture, resultMsg)

    override fun onConsoleMessage(message: ConsoleMessage): Boolean {
        if (message.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
            PageTrace.add(traceKey, TraceKind.JS, "${message.message()} @${message.sourceId()}:${message.lineNumber()}")
        }
        return false
    }

    override fun onProgressChanged(view: WebView, newProgress: Int) {
        shown = WeakReference(view)
        progress.update(newProgress)
    }

    override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
        callback.invoke(origin, false, false)
    }

    override fun onShowCustomView(view: View, callback: CustomViewCallback) = fullscreen.show(view, callback)

    override fun onHideCustomView() {
        fullscreen.exit()
    }

    override fun onShowFileChooser(
        webView: WebView,
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: FileChooserParams,
    ): Boolean = files?.onShowFileChooser(webView, filePathCallback, fileChooserParams)
        ?: super.onShowFileChooser(webView, filePathCallback, fileChooserParams)

    override fun onJsAlert(view: WebView, url: String?, message: String?, result: JsResult): Boolean =
        ask(url, message, result, null, cancelable = false)

    override fun onJsConfirm(view: WebView, url: String?, message: String?, result: JsResult): Boolean =
        ask(url, message, result, null, cancelable = true)

    override fun onJsPrompt(
        view: WebView,
        url: String?,
        message: String?,
        defaultValue: String?,
        result: JsPromptResult,
    ): Boolean {
        if (message == PreCall.TOKEN) {
            val host = Uri.parse(url.orEmpty()).host.orEmpty()
            when {
                LockGate.locked -> result.confirm("stop")
                host == RequestFilter.ASSET_HOST -> result.confirm("go")
                else -> PreCall.ask(host, defaultValue == "video", result)
            }
            return true
        }
        val field = EditText(activity).apply { setText(defaultValue.orEmpty()) }
        return ask(url, message, result, field, cancelable = true) { result.confirm(field.text.toString()) }
    }

    fun close() {
        popups.cover()
        dismissAsk()
    }

    fun destroy() {
        popups.close()
        dismissAsk()
    }

    private fun dismissAsk() {
        PreCall.answer(false)
        dialog?.setOnDismissListener(null)
        dialog?.dismiss()
        dialog = null
        waiting?.cancel()
        waiting = null
    }

    private fun ask(
        url: String?,
        message: String?,
        result: JsResult,
        field: EditText?,
        cancelable: Boolean,
        accept: () -> Unit = { result.confirm() },
    ): Boolean {
        if (activity.isFinishing || activity.isDestroyed || LockGate.locked) {
            result.cancel()
            return true
        }
        dismissAsk()
        waiting = result
        var answered = false
        fun answer(block: () -> Unit) {
            if (answered) return
            answered = true
            waiting = null
            block()
        }
        val builder = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(Uri.parse(url.orEmpty()).host)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok) { _: DialogInterface, _: Int -> answer(accept) }
            .setOnDismissListener { answer { result.cancel() } }
        if (cancelable) builder.setNegativeButton(android.R.string.cancel) { _: DialogInterface, _: Int -> answer { result.cancel() } }
        field?.let { builder.setView(it) }
        dialog = builder.create().also {
            if (LockStore(activity).captureBlocked()) it.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            it.window?.setGravity(Gravity.BOTTOM)
            it.window?.setBackgroundDrawable(
                GradientDrawable().apply {
                    setColor(0xFF19181C.toInt())
                    cornerRadius = 30 * activity.resources.displayMetrics.density
                    setStroke(2, 0xFF4A474E.toInt())
                },
            )
            it.show()
        }
        return true
    }
}
