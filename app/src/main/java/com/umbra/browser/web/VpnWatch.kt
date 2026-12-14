package com.umbra.browser.web

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.umbra.browser.R

internal class VpnWatch(private val activity: Activity) {
    private val handler = Handler(Looper.getMainLooper())
    private var wasOpen = false
    private val tick = object : Runnable {
        override fun run() {
            val blocked = ProxyRoute.blocking()
            if (blocked && wasOpen) {
                Toast.makeText(activity.applicationContext, R.string.vpn_cut, Toast.LENGTH_LONG).show()
                activity.finish()
                return
            }
            if (!blocked) wasOpen = true
            handler.postDelayed(this, 1000L)
        }
    }

    fun start() {
        handler.post(tick)
    }

    fun stop() {
        handler.removeCallbacks(tick)
    }
}
