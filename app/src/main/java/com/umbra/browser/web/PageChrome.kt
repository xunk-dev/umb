package com.umbra.browser.web

import android.app.Activity
import android.app.AlertDialog
import android.content.DialogInterface
import android.net.Uri
import android.view.View
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.EditText

class PageChrome(
    private val activity: Activity,
    private val fullscreen: Fullscreen,
    private val files: WebChromeClient?,
) : WebChromeClient() {
    private var dialog: AlertDialog? = null
    private var waiting: JsResult? = null
    val progress = LoadProgress()

    override fun onProgressChanged(view: WebView, newProgress: Int) {
        progress.update(newProgress)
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
        val field = EditText(activity).apply { setText(defaultValue.orEmpty()) }
        return ask(url, message, result, field, cancelable = true) { result.confirm(field.text.toString()) }
    }

    fun close() {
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
        if (activity.isFinishing || activity.isDestroyed) {
            result.cancel()
            return true
        }
        close()
        waiting = result
        var answered = false
        fun answer(block: () -> Unit) {
            if (answered) return
            answered = true
            waiting = null
            block()
        }
        val builder = AlertDialog.Builder(activity)
            .setTitle(Uri.parse(url.orEmpty()).host)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok) { _: DialogInterface, _: Int -> answer(accept) }
            .setOnDismissListener { answer { result.cancel() } }
        if (cancelable) builder.setNegativeButton(android.R.string.cancel) { _: DialogInterface, _: Int -> answer { result.cancel() } }
        field?.let { builder.setView(it) }
        dialog = builder.show()
        return true
    }
}
