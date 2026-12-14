package com.umbra.browser.web

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class FilePicker(activity: ComponentActivity) {
    private var pending: ValueCallback<Array<Uri>>? = null
    private val launcher =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data.takeIf { result.resultCode == Activity.RESULT_OK }
            deliver(data?.let { uris(it) })
        }

    fun client(): WebChromeClient = object : WebChromeClient() {
        override fun onShowFileChooser(
            webView: WebView,
            filePathCallback: ValueCallback<Array<Uri>>,
            fileChooserParams: FileChooserParams,
        ): Boolean {
            deliver(null)
            pending = filePathCallback
            open(fileChooserParams)
            return true
        }
    }

    fun cancel() = deliver(null)

    private fun open(params: WebChromeClient.FileChooserParams) {
        val types = mimeTypes(params.acceptTypes)
        val intent = Intent(Intent.ACTION_GET_CONTENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(types.singleOrNull() ?: "*/*")
        if (types.size > 1) intent.putExtra(Intent.EXTRA_MIME_TYPES, types.toTypedArray())
        val many = params.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, many)
        try {
            launcher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            deliver(null)
        }
    }

    private fun uris(data: Intent): Array<Uri>? {
        val clip = data.clipData
        if (clip != null) return Array(clip.itemCount) { clip.getItemAt(it).uri }
        return data.data?.let { arrayOf(it) }
    }

    private fun deliver(value: Array<Uri>?) {
        pending?.onReceiveValue(value)
        pending = null
    }

    companion object {
        fun mimeTypes(accept: Array<String>): List<String> {
            val parts = accept.flatMap { it.split(',') }.map { it.trim() }.filter { it.isNotEmpty() }
            return if (parts.all { '/' in it }) parts.distinct() else emptyList()
        }
    }
}
