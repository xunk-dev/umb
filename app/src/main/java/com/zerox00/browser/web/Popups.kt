package com.zerox00.browser.web

import android.app.Activity
import android.graphics.Color
import android.net.Uri
import android.os.Message
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.GeolocationPermissions
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentDialog
import androidx.activity.OnBackPressedCallback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.zerox00.browser.R
import com.zerox00.browser.lock.LockGate
import com.zerox00.browser.lock.LockStore
import com.zerox00.browser.sites.Site

internal class Popups(
    private val activity: Activity,
    private val files: WebChromeClient?,
    private val downloads: (WebView) -> Unit,
) {
    private var dialog: ComponentDialog? = null
    private var page: WebView? = null
    private var site: Site? = null
    private var script: () -> String = { "" }
    private val uncover: () -> Unit = {
        dialog?.show()
        page?.onResume()
    }

    val isOpen: Boolean get() = dialog != null

    fun cover() {
        val window = dialog ?: return
        window.hide()
        page?.onPause()
        LockGate.opens += uncover
    }

    init {
        (activity as? LifecycleOwner)?.lifecycle?.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) page?.onPause()
            if (event == Lifecycle.Event.ON_RESUME && !LockGate.locked) page?.onResume()
        })
    }

    fun bind(owner: Site, build: () -> String) {
        site = owner
        script = build
    }

    fun open(parent: WebView, gesture: Boolean, message: Message): Boolean {
        val owner = site ?: return false
        if (!gesture || LockGate.locked || activity.isFinishing || activity.isDestroyed) return false
        val hit = parent.hitTestResult
        val link = PopupRoute.sameTab(hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE, hit.extra, parent.url)
        if (link != null && AppLinks.isHandoff(link)) {
            AppLinks.handoff(activity, link)
            return false
        }
        if (link != null) {
            if (!AppLinks.isStore(Uri.parse(link).host.orEmpty(), Uri.parse(link).path.orEmpty())) parent.loadUrl(link)
            return false
        }
        val transport = message.obj as? WebView.WebViewTransport ?: return false
        close()
        val child = build(owner) ?: return false
        show(child)
        transport.webView = child
        message.sendToTarget()
        return true
    }

    private fun build(owner: Site): WebView? {
        val child = WebView(activity)
        val slot = AccountSlots(activity).current(owner.key)
        val profile = SiteProfile.nameFor(activity, owner.key, slot)
        val separated = if (profile != null) SiteProfile.assign(child, profile) else slot == 0
        if (!separated) {
            child.destroy()
            return null
        }
        WebSetup.apply(child, owner, script(), ::close, {}, {})
        child.settings.setSupportMultipleWindows(false)
        downloads(child)
        return child
    }

    private fun show(child: WebView) {
        val title = TextView(activity).apply {
            setTextColor(Color.WHITE)
            textDirection = TextView.TEXT_DIRECTION_LTR
            maxLines = 1
        }
        child.webChromeClient = client(title)
        val window = ComponentDialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar)
        window.setContentView(layout(title, child))
        window.onBackPressedDispatcher.addCallback(window, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (child.canGoBack()) child.goBack() else close()
            }
        })
        window.setOnCancelListener { close() }
        window.window?.let {
            if (LockStore(activity).captureBlocked()) it.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            it.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        page = child
        dialog = window
        window.show()
    }

    private fun layout(title: TextView, child: WebView): LinearLayout {
        val gap = (GAP_DP * activity.resources.displayMetrics.density).toInt()
        val exit = Button(activity).apply {
            setText(R.string.capsule_close)
            setOnClickListener { close() }
        }
        val bar = LinearLayout(activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(gap, 0, gap, 0)
            addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(exit)
        }
        return LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setBackgroundColor(BAR_COLOR)
            addView(bar)
            addView(child, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }
    }

    private fun client(title: TextView): WebChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
            title.text = PopupRoute.label(view.url)
        }

        override fun onCloseWindow(window: WebView) {
            window.post { if (page === window) close() }
        }

        override fun onShowFileChooser(view: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean =
            files?.onShowFileChooser(view, callback, params) ?: false

        override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
            callback.invoke(origin, false, false)
        }
    }

    fun close() {
        LockGate.opens -= uncover
        val window = dialog
        val child = page
        dialog = null
        page = null
        window?.dismiss()
        child?.let {
            (it.parent as? ViewGroup)?.removeView(it)
            it.destroy()
        }
    }

    private companion object {
        const val GAP_DP = 12
        const val BAR_COLOR = 0xFF19181C.toInt()
    }
}
