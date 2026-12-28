package com.zerox00.browser.web

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.ContextWrapper
import android.text.InputType
import android.view.WindowManager
import android.webkit.HttpAuthHandler
import android.webkit.WebView
import android.widget.EditText
import android.widget.LinearLayout
import com.zerox00.browser.R
import com.zerox00.browser.lock.LockGate
import com.zerox00.browser.lock.LockStore

internal object HttpLogin {
    private var open: AlertDialog? = null

    fun ask(view: WebView, handler: HttpAuthHandler, host: String): Boolean {
        val activity = activityOf(view.context) ?: return false
        if (LockGate.locked || activity.isFinishing || activity.isDestroyed || open?.isShowing == true) return false
        val user = field(activity, R.string.web_login_user, InputType.TYPE_CLASS_TEXT)
        val secret = field(activity, R.string.web_login_password, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        val body = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val side = (SIDE_DP * resources.displayMetrics.density).toInt()
            setPadding(side, 0, side, 0)
            addView(user)
            addView(secret)
        }
        val dialog = AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.web_login_title, host))
            .setView(body)
            .setPositiveButton(R.string.lock_ok) { _, _ -> handler.proceed(user.text.toString(), secret.text.toString()) }
            .setNegativeButton(R.string.proxy_cancel) { _, _ -> handler.cancel() }
            .setOnCancelListener { handler.cancel() }
            .create()
        if (LockStore(activity).captureBlocked()) dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val cover: () -> Unit = { dialog.cancel() }
        LockGate.covers += cover
        dialog.setOnDismissListener {
            LockGate.covers -= cover
            open = null
        }
        open = dialog
        dialog.show()
        return true
    }

    private fun field(context: Context, hintText: Int, type: Int): EditText = EditText(context).apply {
        setHint(hintText)
        inputType = type
    }

    private fun activityOf(context: Context): Activity? =
        generateSequence(context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()

    private const val SIDE_DP = 20
}
